package ch.no1hardy.service.service;

import ch.no1hardy.service.dashboard.service.DashboardService;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.user.service.ApplicationService;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.user.service.ProfileService;
import ch.no1hardy.service.user.service.SignupService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
class UserPointsDataTest {
    @Autowired
    private ProfileService profileService;
    @Autowired
    private SignupService signupService;
    @Autowired
    private LoginHooks loginHooks;
    @Autowired
    private ApplicationService applicationService;
    @Autowired
    private LeaderboardService leaderboardService;
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private MailService mailService;
    @MockitoBean
    private StorageService storageService;

    @BeforeEach
    void beforeEach() {
        insertUser("me", 12, 7);
        SecurityHelper.mockUserLogin(authService, "me");
    }

    private void insertUser(String id, int points, Integer lastReviewedPoints) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, email_verified_at, application_reviewed_at," +
                        " user_application_status) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0, now(), now(), 1)",
                id, id + "@example.com", id
        );
        jdbcTemplate.update(
                "insert into user_points (user_id, total, last_reviewed) values (?, ?, ?)", id, points,
                lastReviewedPoints
        );
    }

    private void assertPoints(UserRes user, Integer points, Integer lastReviewedPoints) {
        assertThat(user).extracting(UserRes::points, UserRes::lastReviewedPoints)
                .containsExactly(points, lastReviewedPoints);
    }

    @Test
    @DisplayName("get, login and current user - should show the total and the last reviewed points")
    void showsPointsOfOneUser() {
        assertPoints(profileService.get("me"), 12, 7);
        assertPoints((UserRes) loginHooks.buildLoginResponse("me"), 12, 7);
        assertPoints(profileService.getCurrentUser(), 12, 7);
    }

    @Test
    @DisplayName("getCurrentUser() - should show no points without a login")
    void showsNoPointsWithoutLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertPoints(profileService.getCurrentUser(), null, null);
    }

    @Test
    @DisplayName("list, listAll - should show the points of each user, deleted ones included")
    void showsPointsOfEachUser() {
        insertUser("other", 3, null);
        insertUser("gone", 5, 4);
        jdbcTemplate.update("update `beticon-user` set deleted_at = now() where id = 'gone'");

        assertThat(profileService.list()).filteredOn(user -> List.of("me", "other", "gone").contains(user.id()))
                .extracting(UserRes::id, UserRes::points, UserRes::lastReviewedPoints)
                .containsExactlyInAnyOrder(tuple("me", 12, 7), tuple("other", 3, null));
        assertThat(profileService.listAll()).filteredOn(user -> List.of("me", "other", "gone").contains(user.id()))
                .extracting(UserRes::id, UserRes::points, UserRes::lastReviewedPoints)
                .containsExactlyInAnyOrder(tuple("me", 12, 7), tuple("other", 3, null), tuple("gone", 5, 4));
    }

    @Test
    @DisplayName("create(UserReq) - should show 0 points for a new user")
    void showsNoPointsForNewUser() {
        UserRes created = signupService.create(
                new UserReq("newcomer", "secret-password", "new@example.com", "New", "Comer", null, null)
        );

        assertPoints(created, 0, 0);
        assertPoints(profileService.get(created.id()), 0, 0);
    }

    @Test
    @DisplayName("writes - should answer with the points of the user")
    void answersWritesWithPoints() {
        assertPoints(
                profileService.update("me", new UserReq("renamed", null, "me2@example.com", null, null, null, null)),
                12, 7
        );
        assertPoints(profileService.updateAvatar(new MockMultipartFile("avatar", new byte[]{1})), 12, 7);
        assertPoints(applicationService.approveUser("me"), 12, 7);
        assertPoints(applicationService.denyUser("me"), 12, 7);
        assertPoints(applicationService.denyUser("me"), 12, 7);
        assertPoints(applicationService.approveUser("me"), 12, 7);
        assertPoints(profileService.delete("me"), 12, 7);
    }

    @Test
    @DisplayName("getLeaderboard() - should rank by the total, and before that by the last reviewed points")
    void ranksByPoints() {
        insertUser("other", 10, 9);

        assertThat(leaderboardService.getLeaderboard()).filteredOn(r -> List.of("me", "other").contains(r.id()))
                .extracting(RankingRes::id, RankingRes::points)
                .containsExactly(tuple("me", 12), tuple("other", 10));
        RankingRes me = leaderboardService.getLeaderboard().stream().filter(r -> r.id().equals("me")).findFirst()
                .orElseThrow();
        RankingRes other = leaderboardService.getLeaderboard().stream().filter(r -> r.id().equals("other")).findFirst()
                .orElseThrow();
        assertThat(other.ranking() - me.ranking()).isEqualTo(1);
        assertThat(other.prevRanking() - me.prevRanking()).isEqualTo(-1);
    }

    @Test
    @DisplayName("dashboard - should sum the points of the active users and show the user's own total")
    void showsPointsOnDashboard() {
        int before = dashboardService.getDashboard().globalStats().totalPoints();
        insertUser("other", 10, 9);
        insertUser("gone", 100, 4);
        jdbcTemplate.update("update `beticon-user` set deleted_at = now() where id = 'gone'");

        assertThat(dashboardService.getDashboard().globalStats().totalPoints() - before).isEqualTo(10);
        assertThat(dashboardService.getDashboard().userSummary().points()).isEqualTo(12);
    }
}

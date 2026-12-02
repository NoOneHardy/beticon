package ch.no1hardy.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.user.service.SignupService;
import ch.no1hardy.service.user.service.ApplicationService;
import ch.no1hardy.service.service.DashboardService;
import ch.no1hardy.service.service.LeaderboardService;
import ch.no1hardy.service.storage.StorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
class UserFlowTest {
    @Autowired
    private SignupService signupService;
    @Autowired
    private ApplicationService applicationService;
    @Autowired
    private LeaderboardService leaderboardService;
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private MailService mailService;
    @MockitoBean
    private StorageService storageService;

    @BeforeEach
    void insertUsers() {
        insertUser("me-me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me-me");
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "preference", "verification_code", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status)" +
                        " values (?, now(), now(), ?, 'First', 'Last', ?, ?, 0, 0)",
                id, id + "@example.com", passwordEncoder.encode("password of " + id), id
        );
    }

    private Map<String, Object> user(String id) {
        return jdbcTemplate.queryForMap("select * from `beticon-user` where id = ?", id);
    }

    private void set(String id, String assignment) {
        jdbcTemplate.update("update `beticon-user` set " + assignment + " where id = ?", id);
    }

    private int countUsers() {
        return jdbcTemplate.queryForObject("select count(*) from `beticon-user`", Integer.class);
    }

    private static UserReq signup(String username, String email) {
        return new UserReq(username, "secret-password", email, "New", "Comer", "/ignored.png", null);
    }

    @Test
    @DisplayName("create(UserReq) - should mail the new user a stored code")
    void mailsCode() {
        when(mailService.sendMail(any(), any(), any())).thenReturn(true);

        UserRes created = signupService.create(signup("newcomer", "new@example.com"));

        assertThat(
                jdbcTemplate.queryForList(
                        "select user_id from verification_code where type = 0", String.class
                )
        ).containsExactly(created.id());
        verify(mailService).sendMail(eq("new@example.com"), eq("Bestätige deine Emailadresse"), any());
    }

    @Test
    @DisplayName("create(UserReq) - should keep the user when the mail can't be sent")
    void keepsSignupWithoutMail() {
        when(mailService.sendMail(any(), any(), any())).thenReturn(false);

        UserRes created = signupService.create(signup("newcomer", "new@example.com"));

        assertThat(user(created.id())).containsEntry("username", "newcomer");
    }

    @Test
    @DisplayName("Leaderboard - should rank only active, approved players with a verified email")
    void ranksPlayers() {
        set("me-me", "email_verified_at = now(), avatar_url = '/cdn/me.png'");
        applicationService.approveUser("me-me");
        applicationService.approveUser("other");

        assertThat(leaderboardService.getLeaderboard())
                .containsExactly(new RankingRes("me-me", "me-me", "/cdn/me.png", 0, 1, 1));
        assertThat(leaderboardService.getUserLeaderboard()).extracting(ranking -> ranking == null ? null : ranking.id())
                .containsExactly(null, "me-me", null);

        set("me-me", "deleted_at = now()");
        assertThat(leaderboardService.getLeaderboard()).isEmpty();
        assertThat(leaderboardService.getUserLeaderboard()).isEmpty();
    }

    @Test
    @DisplayName("Dashboard - should show whether the Application is approved, denied or not reviewed")
    void showsReview() {
        assertThat(dashboardService.getUserSummary().isConfirmed()).isNull();
        applicationService.approveUser("me-me");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isTrue();
        applicationService.denyUser("me-me");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isFalse();
        set("me-me", "application_reviewed_at = null");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isNull();
    }

    @Test
    @DisplayName("Leaderboard and Dashboard - should need a logged-in user who exists")
    void needsLoginForRanking() {
        SecurityHelper.mockUserLogin(authService, "unknown");

        assertThatThrownBy(() -> leaderboardService.getUserLeaderboard()).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> dashboardService.getUserSummary()).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> dashboardService.getStatistics()).isInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("Home - should count the confirmed players")
    void countsPlayers() {
        assertThat(dashboardService.getParticipantsCount()).isZero();
        set("other", "email_verified_at = now()");
        applicationService.approveUser("other");
        assertThat(dashboardService.getParticipantsCount()).isEqualTo(1);
    }
}

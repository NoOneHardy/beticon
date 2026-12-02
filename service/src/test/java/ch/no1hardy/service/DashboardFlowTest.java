package ch.no1hardy.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.dashboard.service.DashboardService;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.storage.StorageService;
import ch.no1hardy.service.user.service.ApplicationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DashboardFlowTest {
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private ApplicationService applicationService;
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
        insertUser("me");
        SecurityHelper.mockUserLogin(authService, "me");
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "preference", "user_points", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0, 0)",
                id, id + "@example.com", id
        );
    }

    private void confirm(String id, int points) {
        set(id, "email_verified_at = now(), application_reviewed_at = now(), user_application_status = 1");
        jdbcTemplate.update("insert into user_points (user_id, total, last_reviewed) values (?, ?, 0)", id, points);
    }

    private void set(String id, String assignment) {
        jdbcTemplate.update("update `beticon-user` set " + assignment + " where id = ?", id);
    }

    @Test
    @DisplayName("Dashboard - should show whether the Application is approved, denied or not reviewed")
    void showsReview() {
        assertThat(dashboardService.getDashboard().userSummary().isConfirmed()).isNull();
        applicationService.approveUser("me");
        assertThat(dashboardService.getDashboard().userSummary().isConfirmed()).isTrue();
        applicationService.denyUser("me");
        assertThat(dashboardService.getDashboard().userSummary().isConfirmed()).isFalse();
        set("me", "application_reviewed_at = null");
        assertThat(dashboardService.getDashboard().userSummary().isConfirmed()).isNull();
    }

    @Test
    @DisplayName("Dashboard - should sum the points of the active users and show the user's own total")
    void showsPoints() {
        confirm("me", 12);
        insertUser("other");
        confirm("other", 10);
        insertUser("gone");
        confirm("gone", 100);
        set("gone", "deleted_at = now()");

        assertThat(dashboardService.getDashboard().globalStats().totalPoints()).isEqualTo(22);
        assertThat(dashboardService.getDashboard().userSummary().points()).isEqualTo(12);
    }

    @Test
    @DisplayName("Home - should count the confirmed players")
    void countsPlayers() {
        assertThat(dashboardService.getHomeData().players()).isZero();
        insertUser("other");
        set("other", "email_verified_at = now()");
        applicationService.approveUser("other");

        assertThat(dashboardService.getHomeData().players()).isEqualTo(1);
    }
}

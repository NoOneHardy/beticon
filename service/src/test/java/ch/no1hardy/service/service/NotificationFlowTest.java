package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.config.GlobalKey;
import ch.no1hardy.service.notification.domain.NotificationNotFoundException;
import ch.no1hardy.service.front.GlobalData;
import ch.no1hardy.service.notification.NotificationRes;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;

import static ch.no1hardy.service.notification.NotificationType.APPROVAL;
import static ch.no1hardy.service.notification.NotificationType.NEW_GAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class NotificationFlowTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 6, 11, 18, 0);

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private AdminService adminService;
    @Autowired
    private GlobalDataService globalDataService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @MockitoBean
    private AuthService authService;

    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @BeforeEach
    void openRequest() {
        TransactionSynchronizationManager.bindResource(
                entityManagerFactory, new EntityManagerHolder(entityManagerFactory.createEntityManager())
        );
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        insertUser("me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me");
    }

    @AfterEach
    void closeRequest() {
        RequestContextHolder.resetRequestAttributes();
        EntityManagerHolder holder = (EntityManagerHolder) TransactionSynchronizationManager
                .unbindResource(entityManagerFactory);
        holder.getEntityManager().close();
        List.of("notification", "preference", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertNotification(String id, String user, Boolean isRead, LocalDateTime createdAt) {
        jdbcTemplate.update(
                "insert into notification (id, created_at, updated_at, title, content, route, type, is_read, user_id)" +
                        " values (?, ?, ?, 'Title', 'Content', '/route', 'NEW_GAME', ?, ?)",
                id, createdAt, createdAt, isRead, user
        );
    }

    private List<NotificationRes> shown() {
        return ((GlobalData) request.getAttribute(GlobalKey.GLOBAL_DATA.getKey())).notifications();
    }

    private List<String> shownIds() {
        return shown().stream().map(NotificationRes::id).toList();
    }

    private List<String> notificationsOf(String user) {
        return jdbcTemplate.queryForList(
                "select concat(type, ' ', route, ' ', title, ': ', content) from notification" +
                        " where user_id = ? and is_read = false",
                String.class, user
        );
    }

    @Test
    @DisplayName("global data - should show the five latest unread notifications of the logged-in user, newest first")
    void showsLatestUnread() {
        for (int i : List.of(3, 1, 6, 2, 5, 4))
            insertNotification("n" + i, "me", false, BASE.plusHours(i));
        insertNotification("read", "me", true, BASE.plusHours(7));
        insertNotification("unknown", "me", null, BASE.plusHours(8));
        insertNotification("other", "other", false, BASE.plusHours(9));

        globalDataService.updateGlobalData();

        assertThat(shownIds()).containsExactly("n6", "n5", "n4", "n3", "n2");
        assertThat(shown().getFirst())
                .isEqualTo(new NotificationRes("n6", "Title", "Content", "/route", NEW_GAME));
    }

    @Test
    @DisplayName("global data - should show no notifications without a login or for an unknown user")
    void showsNothingWithoutUser() {
        insertNotification("n1", "me", false, BASE);

        SecurityHelper.mockNoLogin(authService);
        globalDataService.updateGlobalData();
        assertThat(shown()).isEmpty();

        SecurityHelper.mockUserLogin(authService, "unknown");
        globalDataService.updateGlobalData();
        assertThat(shown()).isEmpty();
    }

    @Test
    @DisplayName("markNotificationAsRead() - should store it and show the remaining notifications")
    void marksAsRead() {
        insertNotification("n1", "me", false, BASE);
        insertNotification("n2", "me", false, BASE.plusHours(1));
        globalDataService.updateGlobalData();

        notificationService.markNotificationAsRead("n2");

        assertThat(jdbcTemplate.queryForList("select id from notification where is_read", String.class))
                .containsExactly("n2");
        assertThat(shownIds()).containsExactly("n1");
    }

    @Test
    @DisplayName("markNotificationAsRead() - should reject an unknown notification")
    void rejectsUnknownNotification() {
        assertThatThrownBy(() -> notificationService.markNotificationAsRead("x"))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessage("Notification with id 'x' not found.");
    }

    @Test
    @DisplayName("approveUser() - should notify only the approved user, and only once")
    void notifiesApproval() {
        adminService.approveUser("me");
        adminService.approveUser("me");

        assertThat(notificationsOf("me")).containsExactly(
                "APPROVAL /leaderboard Anfrage genehmigt: " +
                        "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste."
        );
        assertThat(notificationsOf("other")).isEmpty();
        assertThat(shown()).singleElement().extracting(NotificationRes::type).isEqualTo(APPROVAL);
    }

    @Test
    @DisplayName("denyUser() - should notify only the denied user, and only once")
    void notifiesRejection() {
        adminService.denyUser("me");
        adminService.denyUser("me");

        assertThat(notificationsOf("me")).containsExactly(
                "REJECTION /leaderboard Anfrage abgelehnt: " +
                        "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte einen Admin" +
                        " oder lies dir die Teilnahmebedingungen erneut durch."
        );
        assertThat(notificationsOf("other")).isEmpty();
    }

    @Test
    @DisplayName("approveUser() - should notify despite a stored opt-out, without storing preferences")
    void ignoresOptOutOfApproval() {
        jdbcTemplate.update(
                "insert into preference (user_id, preference_key, preference_value)" +
                        " values ('me', 'notifications.IN_APP.APPROVAL', 'false')"
        );

        adminService.approveUser("me");

        assertThat(notificationsOf("me")).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from preference", Integer.class)).isEqualTo(1);
    }
}

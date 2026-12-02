package ch.no1hardy.service;

import ch.no1hardy.service.user.service.ApplicationService;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationRes;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import ch.no1hardy.service.notification.service.NotificationDelivery;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static ch.no1hardy.service.notification.NotificationType.APPROVAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class ApplicationNotificationFlowTest {
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private ApplicationService applicationService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @MockitoSpyBean
    private NotificationDelivery delivery;

    @BeforeEach
    void bindEntityManager() {
        TransactionSynchronizationManager.bindResource(
                entityManagerFactory, new EntityManagerHolder(entityManagerFactory.createEntityManager())
        );
        insertUser("me");
        insertUser("other");
    }

    @AfterEach
    void unbindEntityManager() {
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

    private List<String> notificationsOf(String user) {
        return jdbcTemplate.queryForList(
                "select concat(type, ' ', route, ' ', title, ': ', content) from notification" +
                        " where user_id = ? and is_read = false",
                String.class, user
        );
    }

    @Test
    @DisplayName("approveUser() - should notify only the approved user, and only once")
    void notifiesApproval() {
        applicationService.approveUser("me");
        applicationService.approveUser("me");

        assertThat(notificationsOf("me")).containsExactly(
                "APPROVAL /leaderboard Anfrage genehmigt: " +
                        "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste."
        );
        assertThat(notificationsOf("other")).isEmpty();
        assertThat(notificationService.getLatestUnread("me")).singleElement()
                .extracting(NotificationRes::type).isEqualTo(APPROVAL);
    }

    @Test
    @DisplayName("denyUser() - should notify only the denied user, and only once")
    void notifiesRejection() {
        applicationService.denyUser("me");
        applicationService.denyUser("me");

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

        applicationService.approveUser("me");

        assertThat(notificationsOf("me")).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from preference", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("Application - should keep the review when its notification cannot be stored")
    void keepsReviewWhenNotificationFails() {
        doThrow(new IllegalStateException("no delivery")).when(delivery).store(any());

        assertThatThrownBy(() -> applicationService.approveUser("me")).hasMessage("no delivery");
        assertThat(applicationStatusOf("me")).isEqualTo(1);

        assertThatThrownBy(() -> applicationService.denyUser("me")).hasMessage("no delivery");
        assertThat(applicationStatusOf("me")).isEqualTo(2);
        assertThat(notificationsOf("me")).isEmpty();
    }

    private Integer applicationStatusOf(String user) {
        return jdbcTemplate.queryForObject(
                "select user_application_status from `beticon-user` where id = ?", Integer.class, user
        );
    }
}

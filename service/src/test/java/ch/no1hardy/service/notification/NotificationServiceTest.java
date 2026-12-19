package ch.no1hardy.service.notification;

import ch.no1hardy.service.notification.domain.NotificationNotFoundException;
import ch.no1hardy.service.notification.persistence.NotificationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static ch.no1hardy.service.notification.NotificationType.APPROVAL;
import static ch.no1hardy.service.notification.NotificationType.NEW_GAME;
import static ch.no1hardy.service.notification.NotificationType.NEW_RESULT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificationServiceTest extends NotificationModuleTestBase {
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 6, 11, 18, 0);

    @Autowired
    private NotificationService service;
    @Autowired
    private TransactionTemplate transaction;

    @MockitoSpyBean
    private NotificationRepository repository;

    private static NotificationMessage message(NotificationType type, String title, String... recipients) {
        return new NotificationMessage(List.of(recipients), type, title, "Content", "/route", Optional.empty());
    }

    private static NotificationMessage referring(String reference, String title, String... recipients) {
        return new NotificationMessage(
                List.of(recipients), NEW_GAME, title, "Content", "/route", Optional.of(reference)
        );
    }

    private void insertNotification(String id, String user, Boolean isRead, LocalDateTime createdAt) {
        jdbcTemplate.update(
                "insert into notification (id, created_at, updated_at, title, content, route, type, is_read, user_id)" +
                        " values (?, ?, ?, 'Title', 'Content', '/route', 'NEW_GAME', ?, ?)",
                id, createdAt, createdAt, isRead, user
        );
    }

    private List<String> stored() {
        return jdbcTemplate.queryForList(
                "select concat(user_id, ' ', type, ' ', title, ' ', content, ' ', route) from notification" +
                        " where is_read = false order by user_id, title",
                String.class
        );
    }

    @Test
    @DisplayName("send() - should store every message for each of its recipients")
    void storesMessages() {
        service.send(List.of(message(NEW_GAME, "a", "me", "other"), message(NEW_RESULT, "b", "other")));

        assertThat(stored()).containsExactly(
                "me NEW_GAME a Content /route", "other NEW_GAME a Content /route", "other NEW_RESULT b Content /route"
        );
    }

    @Test
    @DisplayName("send() - should leave out who opted out of the type")
    void respectsOptOut() {
        optOut("me", "notifications.IN_APP.NEW_RESULT");
        optOut("other", "notifications.IN_APP.NEW_GAME");

        service.send(List.of(message(NEW_RESULT, "a", "me", "other")));

        assertThat(stored()).containsExactly("other NEW_RESULT a Content /route");
    }

    @Test
    @DisplayName("send() - should always deliver a type that cannot be opted out of, without reading preferences")
    void deliversUnofferedTypes() {
        optOut("me", "notifications.IN_APP.APPROVAL");

        service.send(List.of(message(APPROVAL, "a", "me")));

        assertThat(stored()).hasSize(1);
        verifyNoInteractions(store);
    }

    @Test
    @DisplayName("send() - should deliver after the commit")
    void deliversAfterCommit() {
        transaction.executeWithoutResult(status -> {
            service.send(List.of(message(NEW_GAME, "a", "me")));
            assertThat(stored()).isEmpty();
        });

        assertThat(stored()).hasSize(1);
    }

    @Test
    @DisplayName("should deliver nothing when the transaction is rolled back")
    void dropsOnRollback() {
        transaction.executeWithoutResult(status -> {
            service.send(List.of(message(NEW_GAME, "a", "me")));
            service.sendOrLogFailure(List.of(message(NEW_GAME, "b", "me")));
            status.setRollbackOnly();
        });

        assertThat(stored()).isEmpty();
    }

    @Test
    @DisplayName("should store nothing when the delivery fails halfway, at reading the preferences or at storing")
    void storesAllOrNothing() {
        doThrow(new IllegalStateException("preferences failed")).when(store).getValues(eq("other"), any());
        assertThatThrownBy(() -> service.send(List.of(message(NEW_GAME, "a", "me", "other"))))
                .hasMessage("preferences failed");

        assertThatThrownBy(() -> service.send(List.of(message(APPROVAL, "a", "me", "unknown"))))
                .isInstanceOf(RuntimeException.class);

        assertThat(stored()).isEmpty();
    }

    @Test
    @DisplayName("should add preference defaults in the transaction that stores the notifications, after the commit too")
    void addsDefaultsInTransaction() {
        List<String> transactions = new ArrayList<>();
        doAnswer(call -> {
            boolean active = TransactionSynchronizationManager.isActualTransactionActive();
            return transactions.add(active ? TransactionSynchronizationManager.getCurrentTransactionName() : "none");
        }).when(store).putMissing(any(), any());

        service.send(List.of(message(NEW_GAME, "a", "me")));
        transaction.executeWithoutResult(status -> service.send(List.of(message(NEW_GAME, "a", "me"))));

        assertThat(transactions).hasSize(2).allMatch(name -> name != null && name.contains("NotificationDelivery"));
    }

    @Test
    @DisplayName("send() - should fail the caller when the delivery fails, also after the commit")
    void failsCaller() {
        doThrow(new IllegalStateException("delivery failed")).when(store).getValues(any(), any());
        List<NotificationMessage> messages = List.of(message(NEW_GAME, "a", "me"));

        assertThatThrownBy(() -> service.send(messages)).hasMessage("delivery failed");
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> service.send(messages)))
                .hasMessage("delivery failed");
        assertThat(stored()).isEmpty();
    }

    @Test
    @DisplayName("sendOrLogFailure() - should deliver after the commit and not fail the caller when that fails")
    void logsFailure() {
        List<NotificationMessage> messages = List.of(message(NEW_GAME, "a", "me"));
        transaction.executeWithoutResult(status -> {
            service.sendOrLogFailure(messages);
            assertThat(stored()).isEmpty();
        });
        assertThat(stored()).hasSize(1);

        doThrow(new IllegalStateException("delivery failed")).when(store).getValues(any(), any());
        assertThatCode(() -> service.sendOrLogFailure(messages)).doesNotThrowAnyException();
        assertThatCode(() -> transaction.executeWithoutResult(status -> service.sendOrLogFailure(messages)))
                .doesNotThrowAnyException();
        assertThat(stored()).hasSize(1);
    }

    private List<String> storedTitles() {
        return jdbcTemplate.queryForList("select title from notification order by title", String.class);
    }

    @Test
    @DisplayName("withdrawOrLogFailure() - should delete the read and unread notifications with the reference only")
    void withdrawsByReference() {
        service.send(
                List.of(
                        referring("r1", "a", "me", "other"), referring("r2", "b", "me"), message(NEW_GAME, "c", "me")
                )
        );
        jdbcTemplate.update("update notification set is_read = true where user_id = 'me'");

        service.withdrawOrLogFailure("r1");

        assertThat(storedTitles()).containsExactly("b", "c");
    }

    @Test
    @DisplayName("withdrawOrLogFailure() - should delete after the commit, before what is sent after it")
    void withdrawsAfterCommit() {
        service.send(List.of(referring("r1", "old", "me")));

        transaction.executeWithoutResult(status -> {
            service.withdrawOrLogFailure("r1");
            service.send(List.of(referring("r1", "new", "me")));
            assertThat(storedTitles()).containsExactly("old");
        });

        assertThat(storedTitles()).containsExactly("new");
    }

    @Test
    @DisplayName("withdrawOrLogFailure() - should keep the notifications when the transaction is rolled back")
    void keepsOnRollback() {
        service.send(List.of(referring("r1", "a", "me")));

        transaction.executeWithoutResult(status -> {
            service.withdrawOrLogFailure("r1");
            status.setRollbackOnly();
        });

        assertThat(storedTitles()).containsExactly("a");
    }

    @Test
    @DisplayName("withdrawOrLogFailure() - should not fail the caller when deleting fails")
    void logsFailedWithdrawal() {
        doThrow(new IllegalStateException("deleting failed")).when(repository).deleteByReference("r1");

        assertThatCode(() -> transaction.executeWithoutResult(status -> service.withdrawOrLogFailure("r1")))
                .doesNotThrowAnyException();

        verify(repository).deleteByReference("r1");
    }

    @Test
    @DisplayName("getLatestUnread() - should return the five latest unread notifications of the user, newest first")
    void returnsLatestUnread() {
        for (int i : List.of(3, 1, 6, 2, 5, 4))
            insertNotification("n" + i, "me", false, BASE.plusHours(i));
        insertNotification("read", "me", true, BASE.plusHours(7));
        insertNotification("unknown", "me", null, BASE.plusHours(8));
        insertNotification("other", "other", false, BASE.plusHours(9));

        List<NotificationRes> latest = service.getLatestUnread("me");

        assertThat(latest).extracting(NotificationRes::id).containsExactly("n6", "n5", "n4", "n3", "n2");
        assertThat(latest.getFirst())
                .isEqualTo(new NotificationRes("n6", "Title", "Content", "/route", NEW_GAME));
        assertThat(service.getLatestUnread("unknown")).isEmpty();
    }

    @Test
    @DisplayName("markNotificationAsRead() - should store it")
    void marksAsRead() {
        insertNotification("n1", "me", false, BASE);

        service.markNotificationAsRead("n1");

        assertThat(stored()).isEmpty();
    }

    @Test
    @DisplayName("markNotificationAsRead() - should reject an unknown notification")
    void rejectsUnknown() {
        assertThatThrownBy(() -> service.markNotificationAsRead("x"))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessage("Notification with id 'x' not found.");
    }
}

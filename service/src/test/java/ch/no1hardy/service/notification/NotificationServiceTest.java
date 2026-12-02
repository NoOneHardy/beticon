package ch.no1hardy.service.notification;

import ch.no1hardy.service.notification.domain.NotificationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
import static org.mockito.Mockito.verifyNoInteractions;

class NotificationServiceTest extends NotificationModuleTestBase {
    @TestConfiguration
    static class Listener {
        @Autowired
        private NotificationService service;

        List<String> seen;
        int events;
        boolean fails;

        @EventListener
        void on(NotificationsChanged event) {
            events++;
            seen = service.getLatestUnread("me").stream().map(NotificationRes::title).toList();
            if (fails) throw new IllegalStateException("refresh failed");
        }
    }

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 6, 11, 18, 0);

    @Autowired
    private NotificationService service;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private Listener listener;

    @BeforeEach
    void resetListener() {
        listener.seen = null;
        listener.events = 0;
        listener.fails = false;
    }

    private static NotificationMessage message(NotificationType type, String title, String... recipients) {
        return new NotificationMessage(List.of(recipients), type, title, "Content", "/route");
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
    @DisplayName("send() - should store every message for each of its recipients and announce that once")
    void storesMessages() {
        service.send(List.of(message(NEW_GAME, "a", "me", "other"), message(NEW_RESULT, "b", "other")));

        assertThat(stored()).containsExactly(
                "me NEW_GAME a Content /route", "other NEW_GAME a Content /route", "other NEW_RESULT b Content /route"
        );
        assertThat(listener.events).isEqualTo(1);
        assertThat(listener.seen).containsExactly("a");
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
    @DisplayName("send() - should deliver after the commit, visible to whom it is announced to")
    void deliversAfterCommit() {
        transaction.executeWithoutResult(status -> {
            service.send(List.of(message(NEW_GAME, "a", "me")));
            assertThat(stored()).isEmpty();
            assertThat(listener.events).isZero();
        });

        assertThat(stored()).hasSize(1);
        assertThat(listener.seen).containsExactly("a");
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
        assertThat(listener.events).isZero();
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
        assertThat(listener.events).isZero();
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
        listener.fails = true;
        List<NotificationMessage> messages = List.of(message(NEW_GAME, "a", "me"));

        assertThatThrownBy(() -> service.send(messages)).hasMessage("refresh failed");
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> service.send(messages)))
                .hasMessage("refresh failed");
        assertThat(stored()).hasSize(2);
    }

    @Test
    @DisplayName("sendOrLogFailure() - should deliver after the commit and not fail the caller when that fails")
    void logsFailure() {
        listener.fails = true;
        List<NotificationMessage> messages = List.of(message(NEW_GAME, "a", "me"));

        assertThatCode(() -> service.sendOrLogFailure(messages)).doesNotThrowAnyException();
        assertThatCode(() -> transaction.executeWithoutResult(status -> {
            service.sendOrLogFailure(messages);
            assertThat(stored()).hasSize(1);
        })).doesNotThrowAnyException();

        assertThat(stored()).hasSize(2);
        assertThat(listener.events).isEqualTo(2);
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
    @DisplayName("markNotificationAsRead() - should store it and announce it with the remaining notifications")
    void marksAsRead() {
        insertNotification("n1", "me", false, BASE);

        service.markNotificationAsRead("n1");

        assertThat(stored()).isEmpty();
        assertThat(listener.events).isEqualTo(1);
        assertThat(listener.seen).isEmpty();
    }

    @Test
    @DisplayName("markNotificationAsRead() - should store nothing when a later step fails")
    void rollsBackRead() {
        insertNotification("n1", "me", false, BASE);
        listener.fails = true;

        assertThatThrownBy(() -> service.markNotificationAsRead("n1")).hasMessage("refresh failed");

        assertThat(stored()).hasSize(1);
    }

    @Test
    @DisplayName("markNotificationAsRead() - should reject an unknown notification")
    void rejectsUnknown() {
        assertThatThrownBy(() -> service.markNotificationAsRead("x"))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessage("Notification with id 'x' not found.");
    }
}

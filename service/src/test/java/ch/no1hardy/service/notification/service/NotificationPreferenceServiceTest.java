package ch.no1hardy.service.notification.service;

import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.notification.NotificationModuleTestBase;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.notification.web.NotificationPreferenceReq;
import ch.no1hardy.service.notification.web.NotificationPreferenceRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static ch.no1hardy.service.notification.NotificationType.APPROVAL;
import static ch.no1hardy.service.notification.NotificationType.NEW_GAME;
import static ch.no1hardy.service.notification.NotificationType.NEW_RESULT;
import static ch.no1hardy.service.notification.NotificationType.RANKING_UPDATE;
import static ch.no1hardy.service.notification.domain.Channel.EMAIL;
import static ch.no1hardy.service.notification.domain.Channel.IN_APP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verifyNoInteractions;

class NotificationPreferenceServiceTest extends NotificationModuleTestBase {
    @Autowired
    private NotificationPreferenceService service;

    private static NotificationPreferenceRes res(NotificationType type, boolean selected) {
        return new NotificationPreferenceRes(type, IN_APP, selected);
    }

    private static NotificationPreferenceReq req(NotificationType type, boolean selected) {
        return new NotificationPreferenceReq(type, IN_APP, selected);
    }

    @Test
    @DisplayName("getNotificationPrefs() - should select everything by default and store that once")
    void storesDefaults() {
        for (int i = 0; i < 2; i++) {
            assertThat(service.getNotificationPrefs().orElseThrow())
                    .containsExactly(res(NEW_GAME, true), res(NEW_RESULT, true), res(RANKING_UPDATE, true));
            assertThat(preferencesOf("me")).hasSize(3);
        }
    }

    @Test
    @DisplayName("getNotificationPrefs() - should list stored preferences first when defaults are missing")
    void listsStoredFirst() {
        optOut("me", "notifications.IN_APP.RANKING_UPDATE");
        optOut("me", "notifications.EMAIL.APPROVAL");

        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(RANKING_UPDATE, false), res(NEW_GAME, true), res(NEW_RESULT, true));
        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(NEW_GAME, true), res(NEW_RESULT, true), res(RANKING_UPDATE, false));
    }

    @Test
    @DisplayName("should answer empty and store nothing without a login")
    void ignoresMissingUser() {
        SecurityHelper.mockNoLogin(authService);

        assertThat(service.getNotificationPrefs()).isEmpty();
        assertThat(service.updateNotificationPrefs(List.of(req(NEW_GAME, false)))).isEmpty();
        verifyNoInteractions(store);
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should change only the sent preferences of the logged-in user")
    void updatesSent() {
        assertThat(service.updateNotificationPrefs(List.of(req(NEW_RESULT, false))).orElseThrow())
                .containsExactly(res(NEW_GAME, true), res(NEW_RESULT, false), res(RANKING_UPDATE, true));
        assertThat(service.hasDisabled("me", IN_APP, NEW_RESULT)).isTrue();
        assertThat(service.hasDisabled("other", IN_APP, NEW_RESULT)).isFalse();

        service.updateNotificationPrefs(List.of(req(NEW_RESULT, true)));

        assertThat(service.hasDisabled("me", IN_APP, NEW_RESULT)).isFalse();
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should keep the last value of a preference sent twice")
    void keepsLastValue() {
        service.updateNotificationPrefs(List.of(req(NEW_GAME, true), req(NEW_GAME, false)));

        assertThat(service.hasDisabled("me", IN_APP, NEW_GAME)).isTrue();
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should skip preferences that are not offered or incomplete")
    void skipsUnknown() {
        assertThat(
                service.updateNotificationPrefs(
                        List.of(
                                new NotificationPreferenceReq(NEW_GAME, EMAIL, false), req(APPROVAL, false),
                                new NotificationPreferenceReq(null, IN_APP, false),
                                new NotificationPreferenceReq(NEW_GAME, null, false), req(NEW_RESULT, false)
                        )
                ).orElseThrow()
        ).containsExactly(res(NEW_GAME, true), res(NEW_RESULT, false), res(RANKING_UPDATE, true));
        assertThat(preferencesOf("me")).hasSize(3);
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should fail for an empty list element and change nothing")
    void failsForNullElement() {
        List<NotificationPreferenceReq> prefs = new ArrayList<>();
        prefs.add(req(NEW_GAME, false));
        prefs.add(null);

        assertThatThrownBy(() -> service.updateNotificationPrefs(prefs)).isInstanceOf(NullPointerException.class);
        assertThat(service.hasDisabled("me", IN_APP, NEW_GAME)).isFalse();
    }

    @Test
    @DisplayName("getNotificationPrefs() - should keep every stored opt-out, whichever notification it is for")
    void readsEveryOptOut() {
        optOut("me", "notifications.IN_APP.NEW_GAME");
        optOut("me", "notifications.IN_APP.NEW_RESULT");
        optOut("me", "notifications.IN_APP.RANKING_UPDATE");

        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(NEW_GAME, false), res(NEW_RESULT, false), res(RANKING_UPDATE, false));
    }

    @Test
    @DisplayName("hasDisabled() - should keep an opt-out that is stored while the defaults are added")
    void keepsConcurrentOptOut() {
        doAnswer(call -> {
            optOut("me", "notifications.IN_APP.NEW_GAME");
            return Map.of();
        }).when(store).getValues(any(), any());

        service.hasDisabled("me", IN_APP, NEW_RESULT);

        assertThat(preferencesOf("me"))
                .isEqualTo(
                        Map.of(
                                "notifications.IN_APP.NEW_GAME", "false", "notifications.IN_APP.NEW_RESULT", "true",
                                "notifications.IN_APP.RANKING_UPDATE", "true"
                        )
                );
    }

    @Test
    @DisplayName("hasDisabled() - should never be true for a notification that is not offered")
    void neverDisablesUnoffered() {
        optOut("me", "notifications.EMAIL.APPROVAL");

        assertThat(service.hasDisabled("me", EMAIL, APPROVAL)).isFalse();
    }

    @Test
    @DisplayName("should add the defaults and store the changes in one transaction")
    void writesInOneTransaction() {
        List<Boolean> inTransaction = new ArrayList<>();
        doAnswer(call -> inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive()))
                .when(store).putMissing(any(), any());
        doAnswer(call -> inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive()))
                .when(store).put(any(), any());

        service.getNotificationPrefs();
        service.updateNotificationPrefs(List.of(req(NEW_GAME, false)));

        assertThat(inTransaction).isNotEmpty().doesNotContain(false);
    }
}

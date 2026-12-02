package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.front.preferences.NotificationPreferenceReq;
import ch.no1hardy.service.front.preferences.NotificationPreferenceRes;
import ch.no1hardy.service.model.notification.NotificationType;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import ch.no1hardy.service.preferences.PreferenceStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static ch.no1hardy.service.model.notification.Channel.EMAIL;
import static ch.no1hardy.service.model.notification.Channel.IN_APP;
import static ch.no1hardy.service.model.notification.NotificationType.APPROVAL;
import static ch.no1hardy.service.model.notification.NotificationType.NEW_GAME;
import static ch.no1hardy.service.model.notification.NotificationType.NEW_RESULT;
import static ch.no1hardy.service.model.notification.NotificationType.RANKING_UPDATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@SpringBootTest
class NotificationPreferencesFlowTest {
    @Autowired
    private PreferencesService service;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuthService authService;
    @MockitoSpyBean
    private PreferenceStore store;

    @BeforeEach
    void insertUsers() {
        insertUser("me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me");
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "preference", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertOptOut(String user, String key) {
        jdbcTemplate.update(
                "insert into preference (user_id, preference_key, preference_value) values (?, ?, 'false')",
                user, key
        );
    }

    private int storedPreferences() {
        return jdbcTemplate.queryForObject("select count(*) from preference", Integer.class);
    }

    private User user(String id) {
        return userRepository.findById(id).orElseThrow();
    }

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
            assertThat(storedPreferences()).isEqualTo(3);
        }
    }

    @Test
    @DisplayName("getNotificationPrefs() - should list stored preferences first when defaults are missing")
    void listsStoredFirst() {
        insertOptOut("me", "notifications.IN_APP.RANKING_UPDATE");
        insertOptOut("me", "notifications.EMAIL.APPROVAL");

        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(RANKING_UPDATE, false), res(NEW_GAME, true), res(NEW_RESULT, true));
        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(NEW_GAME, true), res(NEW_RESULT, true), res(RANKING_UPDATE, false));
    }

    @Test
    @DisplayName("should answer empty and store nothing without a known user")
    void ignoresMissingUser() {
        for (Optional<String> id : List.of(Optional.<String>empty(), Optional.of("unknown"))) {
            when(authService.getLoggedInUserId()).thenReturn(id);

            assertThat(service.getNotificationPrefs()).isEmpty();
            assertThat(service.updateNotificationPrefs(List.of(req(NEW_GAME, false)))).isEmpty();
        }
        assertThat(storedPreferences()).isZero();
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should change only the sent preferences of the logged-in user")
    void updatesSent() {
        assertThat(service.updateNotificationPrefs(List.of(req(NEW_RESULT, false))).orElseThrow())
                .containsExactly(res(NEW_GAME, true), res(NEW_RESULT, false), res(RANKING_UPDATE, true));
        assertThat(service.hasDisabledNotification(user("me"), IN_APP, NEW_RESULT)).isTrue();
        assertThat(service.hasDisabledNotification(user("other"), IN_APP, NEW_RESULT)).isFalse();

        service.updateNotificationPrefs(List.of(req(NEW_RESULT, true)));

        assertThat(service.hasDisabledNotification(user("me"), IN_APP, NEW_RESULT)).isFalse();
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should keep the last value of a preference sent twice")
    void keepsLastValue() {
        service.updateNotificationPrefs(List.of(req(NEW_GAME, true), req(NEW_GAME, false)));

        assertThat(service.hasDisabledNotification(user("me"), IN_APP, NEW_GAME)).isTrue();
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
        assertThat(storedPreferences()).isEqualTo(3);
    }

    @Test
    @DisplayName("updateNotificationPrefs() - should fail for an empty list element and change nothing")
    void failsForNullElement() {
        List<NotificationPreferenceReq> prefs = new ArrayList<>();
        prefs.add(req(NEW_GAME, false));
        prefs.add(null);

        assertThatThrownBy(() -> service.updateNotificationPrefs(prefs)).isInstanceOf(NullPointerException.class);
        assertThat(service.hasDisabledNotification(user("me"), IN_APP, NEW_GAME)).isFalse();
    }

    @Test
    @DisplayName("getNotificationPrefs() - should keep every stored opt-out, whichever notification it is for")
    void readsEveryOptOut() {
        insertOptOut("me", "notifications.IN_APP.NEW_GAME");
        insertOptOut("me", "notifications.IN_APP.NEW_RESULT");
        insertOptOut("me", "notifications.IN_APP.RANKING_UPDATE");

        assertThat(service.getNotificationPrefs().orElseThrow())
                .containsExactly(res(NEW_GAME, false), res(NEW_RESULT, false), res(RANKING_UPDATE, false));
    }

    @Test
    @DisplayName("hasDisabledNotification() - should keep an opt-out that is stored while the defaults are added")
    void keepsConcurrentOptOut() {
        doAnswer(call -> {
            Object stored = call.callRealMethod();
            insertOptOut("me", "notifications.IN_APP.NEW_GAME");
            return stored;
        }).doCallRealMethod().when(store).getValues(any(), any());

        service.hasDisabledNotification(user("me"), IN_APP, NEW_RESULT);

        assertThat(service.hasDisabledNotification(user("me"), IN_APP, NEW_GAME)).isTrue();
    }

    @Test
    @DisplayName("hasDisabledNotification() - should never be true for a notification that is not offered")
    void neverDisablesUnoffered() {
        insertOptOut("me", "notifications.EMAIL.APPROVAL");

        assertThat(service.hasDisabledNotification(user("me"), EMAIL, APPROVAL)).isFalse();
    }

    @Test
    @DisplayName("createRankingNotification() - should notify only users who did not opt out")
    void respectsOptOut() {
        insertOptOut("me", "notifications.IN_APP.RANKING_UPDATE");
        insertOptOut("other", "notifications.IN_APP.NEW_GAME");

        notificationService.createRankingNotification(user("me"), 1);
        notificationService.createRankingNotification(user("other"), 1);

        assertThat(jdbcTemplate.queryForList("select user_id from notification", String.class))
                .containsExactly("other");
    }
}

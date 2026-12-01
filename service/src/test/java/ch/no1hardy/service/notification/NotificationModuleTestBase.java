package ch.no1hardy.service.notification;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.preferences.PreferenceStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class NotificationModuleTestBase {
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected PreferenceStore store;

    protected final Map<String, Map<String, String>> storedPreferences = new HashMap<>();

    @BeforeEach
    void insertUsers() {
        List.of("me", "other").forEach(this::insertUser);
        SecurityHelper.mockUserLogin(authService, "me");
    }

    @BeforeEach
    void storePreferencesInMemory() {
        storedPreferences.clear();
        when(store.getValues(any(), any())).thenAnswer(call -> {
            Map<String, String> values = new HashMap<>(preferencesOf(call.getArgument(0)));
            values.keySet().retainAll(call.<Collection<String>>getArgument(1));
            return values;
        });
        doAnswer(call -> {
            preferencesOf(call.getArgument(0)).putAll(call.getArgument(1));
            return null;
        }).when(store).put(any(), any());
        doAnswer(call -> {
            call.<Map<String, String>>getArgument(1).forEach(preferencesOf(call.getArgument(0))::putIfAbsent);
            return null;
        }).when(store).putMissing(any(), any());
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "`beticon-user`").forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0)",
                id, id + "@example.com", id
        );
    }

    protected Map<String, String> preferencesOf(String user) {
        return storedPreferences.computeIfAbsent(user, id -> new HashMap<>());
    }

    protected void optOut(String user, String key) {
        preferencesOf(user).put(key, "false");
    }
}

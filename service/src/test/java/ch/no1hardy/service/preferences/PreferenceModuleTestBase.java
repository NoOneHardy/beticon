package ch.no1hardy.service.preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;

import java.util.List;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class PreferenceModuleTestBase {
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertUsers() {
        List.of("me", "other").forEach(this::insertUser);
    }

    @AfterEach
    void deleteEverything() {
        List.of("preference", "`beticon-user`").forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0)",
                id, id + "@example.com", id
        );
    }

    protected void insertPreference(String user, String key, String value) {
        jdbcTemplate.update(
                "insert into preference (user_id, preference_key, preference_value) values (?, ?, ?)", user, key, value
        );
    }

    protected List<String> storedPreferences() {
        return jdbcTemplate.queryForList(
                "select concat(user_id, ' ', preference_key, '=', preference_value) from preference" +
                        " order by user_id, preference_key",
                String.class
        );
    }
}

package ch.no1hardy.service.preferences.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.SQLSyntaxErrorException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreferenceMigrationTest {
    private DriverManagerDataSource dataSource;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void migrateToTheOldShape() {
        dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "password"
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        migrateTo("4");
        insertUser("me", null);
        insertUser("other", null);
        insertUser("deleted", "2026-06-01 10:00:00");
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(dataSource).target(version).load().migrate();
    }

    private void insertUser(String id, String deletedAt) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, deleted_at, email, firstname, lastname," +
                        " password, username, role) values (?, now(), now(), ?, 'e', 'A', 'B', 'pw', ?, 0)",
                id, deletedAt, id
        );
    }

    private void insertOld(String user, Integer channel, Integer type, boolean selected, String deletedAt) {
        jdbcTemplate.update(
                "insert into notification_preference (id, created_at, updated_at, deleted_at, user_id, channel, type," +
                        " selected) values (?, now(), now(), ?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(), deletedAt, user, channel, type, selected
        );
    }

    private List<String> migrated() {
        migrateTo("5");
        return jdbcTemplate.queryForList(
                "select concat(user_id, ' ', preference_key, '=', preference_value) from preference", String.class
        );
    }

    @Test
    @DisplayName("should keep whether each user wants each notification, deleted rows and users included")
    void keepsValues() {
        insertOld("me", 0, 1, false, null);
        insertOld("me", 0, 2, true, null);
        insertOld("me", 0, 5, false, "2026-06-01 10:00:00");
        insertOld("other", 0, 1, true, null);
        insertOld("other", 0, 2, false, null);
        insertOld("deleted", 0, 5, false, null);

        assertThat(migrated()).containsExactlyInAnyOrder(
                "me notifications.IN_APP.NEW_GAME=false",
                "me notifications.IN_APP.NEW_RESULT=true",
                "me notifications.IN_APP.RANKING_UPDATE=false",
                "other notifications.IN_APP.NEW_GAME=true",
                "other notifications.IN_APP.NEW_RESULT=false",
                "deleted notifications.IN_APP.RANKING_UPDATE=false"
        );
    }

    @Test
    @DisplayName("should give every channel and type the key of its enum constant")
    void keepsEveryChannelAndType() {
        List<String> channels = List.of("IN_APP", "EMAIL");
        List<String> types = List.of(
                "REMINDER", "NEW_GAME", "NEW_RESULT", "APPROVAL", "REJECTION", "RANKING_UPDATE"
        );
        List<String> expected = new ArrayList<>();
        for (int channel = 0; channel < channels.size(); channel++) {
            for (int type = 0; type < types.size(); type++) {
                boolean selected = (channel + type) % 2 == 0;
                insertOld("me", channel, type, selected, null);
                expected.add("me notifications." + channels.get(channel) + "." + types.get(type) + "=" + selected);
            }
        }

        assertThat(migrated()).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    @DisplayName("should keep the opt-out when a preference is stored more than once")
    void keepsOptOutOfDuplicates() {
        insertOld("me", 0, 1, true, null);
        insertOld("me", 0, 1, false, null);
        insertOld("me", 0, 1, true, null);
        insertOld("me", 0, 2, true, null);
        insertOld("me", 0, 2, true, null);

        assertThat(migrated()).containsExactlyInAnyOrder(
                "me notifications.IN_APP.NEW_GAME=false", "me notifications.IN_APP.NEW_RESULT=true"
        );
    }

    @Test
    @DisplayName("should leave out rows no user can have set, without a user, a channel or a type")
    void leavesOutIncompleteRows() {
        insertOld(null, 0, 1, false, null);
        insertOld("me", null, 1, false, null);
        insertOld("me", 0, null, false, null);

        assertThat(migrated()).isEmpty();
    }

    @Test
    @DisplayName("should drop nothing when a row has a channel or a type without a name")
    void failsForUnnamedOrdinals() {
        insertOld("me", 0, 6, false, null);

        assertThatThrownBy(this::migrated).hasMessageContaining("preference");
        assertThat(jdbcTemplate.queryForObject("select count(*) from notification_preference", Integer.class))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("should drop the old table")
    void dropsOldTable() {
        migrateTo("5");

        assertThatThrownBy(() -> jdbcTemplate.queryForList("select * from notification_preference"))
                .hasRootCauseInstanceOf(SQLSyntaxErrorException.class)
                .rootCause().hasMessageContaining("not found");
    }
}

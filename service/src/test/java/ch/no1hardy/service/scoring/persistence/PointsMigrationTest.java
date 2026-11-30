package ch.no1hardy.service.scoring.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.SQLSyntaxErrorException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PointsMigrationTest {
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void migratePointsInTheOldShape() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa", "password"
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("2").load().migrate();

        insertUser("scored", 17, 10, null);
        insertUser("negative", -3, 0, null);
        insertUser("unreviewed", 4, null, null);
        insertUser("deleted", 9, 8, "2026-06-01 10:00:00");
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                        " values ('sui', 'n', 's', 'f', now(), now())"
        );
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values ('a', 'Gruppe A', false, 0, now(), now())"
        );
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values ('g1', 'a', 'sui', 'sui', now(), now(), now())"
        );
        insertBet("exact", "scored", 10, null);
        insertBet("missed", "scored", 0, null);
        insertBet("open", "scored", null, null);
        insertBet("removed", "deleted", 7, "2026-06-01 10:00:00");

        Flyway.configure().dataSource(dataSource).target("3").load().migrate();
    }

    private void insertUser(String id, int points, Integer lastReviewedPoints, String deletedAt) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, deleted_at, email, firstname, lastname," +
                        " password, points, last_reviewed_points, username, role)" +
                        " values (?, now(), now(), ?, 'e', 'A', 'B', 'pw', ?, ?, ?, 0)",
                id, deletedAt, points, lastReviewedPoints, id
        );
    }

    private void insertBet(String id, String user, Integer points, String deletedAt) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, joker, points, created_at, updated_at, deleted_at)" +
                        " values (?, ?, 'g1', 1, ?, now(), now(), ?)",
                id, user, points, deletedAt
        );
    }

    private List<String> rows(String sql) {
        return jdbcTemplate.query(sql, (row, i) -> {
            StringBuilder values = new StringBuilder();
            for (int column = 1; column <= row.getMetaData().getColumnCount(); column++) {
                values.append(column == 1 ? "" : " ").append(row.getString(column));
            }
            return values.toString();
        });
    }

    @Test
    @DisplayName("should keep the points of every scored bet, deleted ones included")
    void keepsBetPoints() {
        assertThat(rows("select bet_id, user_id, points from bet_points"))
                .containsExactlyInAnyOrder("exact scored 10", "missed scored 0", "removed deleted 7");
    }

    @Test
    @DisplayName("should keep the total and the last reviewed points of every user, deleted ones included")
    void keepsUserPoints() {
        assertThat(rows("select user_id, total, last_reviewed from user_points")).containsExactlyInAnyOrder(
                "scored 17 10", "negative -3 0", "unreviewed 4 null", "deleted 9 8"
        );
    }

    @Test
    @DisplayName("should drop the old columns")
    void dropsOldColumns() {
        for (String sql : List.of(
                "select points from bet", "select points from `beticon-user`",
                "select last_reviewed_points from `beticon-user`"
        )) {
            assertThatThrownBy(() -> jdbcTemplate.queryForList(sql))
                    .hasRootCauseInstanceOf(SQLSyntaxErrorException.class)
                    .rootCause().hasMessageContaining("not found");
        }
    }

    @Test
    @DisplayName("should keep points only for bets and users that exist")
    void referencesBetsAndUsers() {
        assertThatThrownBy(() -> jdbcTemplate.update("insert into bet_points values ('unknown', 'scored', 1)"))
                .hasMessageContaining("Referential integrity");
        assertThatThrownBy(() -> jdbcTemplate.update("insert into user_points values ('unknown', 1, 1)"))
                .hasMessageContaining("Referential integrity");
    }

    @Test
    @DisplayName("should let a bet be removed together with its points")
    void removesPointsWithTheirBet() {
        jdbcTemplate.update("delete from bet where id = 'exact'");

        assertThat(rows("select bet_id from bet_points")).containsExactlyInAnyOrder("missed", "removed");
    }
}

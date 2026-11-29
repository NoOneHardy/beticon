package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.front.dashboard.GlobalStatistics;
import ch.no1hardy.service.front.dashboard.Statistics;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DashboardBetDataTest {
    @Autowired
    private DashboardService service;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    @MockitoBean
    private AuthService authService;

    @BeforeEach
    void beforeEach() {
        insertUser("me");
        insertUser("other");
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                        " values ('sui', 'n', 's', 'f', now(), now())"
        );
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values ('a', 'Gruppe A', false, 0, now(), now())"
        );
        insertGame("g1", 2, 1);
        insertGame("g2", 3, 0);
        insertGame("g3", 1, 0);
        SecurityHelper.mockUserLogin(authService, "me");
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, points," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', 0, ?, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertGame(String id, int home, int guest) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, 'a', 'sui', 'sui', now(), now(), now())",
                id
        );
        jdbcTemplate.update(
                "insert into score (id, game_id, score_team_home, score_team_guest, created_at, updated_at)" +
                        " values (?, ?, ?, ?, now(), now())",
                "result-" + id, id, home, guest
        );
        jdbcTemplate.update("update game set result_id = ? where id = ?", "result-" + id, id);
    }

    private void insertBet(String user, String game, int home, int guest, int joker, String deletedAt) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at," +
                        " updated_at, deleted_at) values (?, ?, ?, ?, ?, ?, now(), now(), ?)",
                user + "-" + game, user, game, home, guest, joker, deletedAt
        );
    }

    @Test
    @DisplayName("getStatistics() - should cover the user's own active bets")
    void coversOwnActiveBets() {
        insertBet("me", "g1", 2, 1, 1, null);
        insertBet("me", "g2", 0, 4, 3, null);
        insertBet("me", "g3", 1, 0, 1, "2026-06-10 10:00:00");
        insertBet("other", "g3", 1, 0, 1, null);

        assertThat(service.getStatistics()).isEqualTo(new Statistics(7, 1, 1));
    }

    @Test
    @DisplayName("getGlobalStatistics() - should cover the active bets of every user")
    void coversActiveBetsOfEveryUser() {
        GlobalStatistics before = service.getGlobalStatistics();
        entityManager.clear();
        insertBet("me", "g1", 2, 1, 1, null);
        insertBet("me", "g2", 0, 4, 3, null);
        insertBet("me", "g3", 1, 0, 1, "2026-06-10 10:00:00");
        insertBet("other", "g2", 0, 4, 2, null);
        insertBet("other", "g3", 1, 0, 1, null);

        GlobalStatistics after = service.getGlobalStatistics();

        assertThat(after.exactBets() - before.exactBets()).isEqualTo(2);
        assertThat(after.wastedJokers() - before.wastedJokers()).isEqualTo(2);
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import org.json.JSONException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class GameBetDataTest {
    @Autowired
    private GameService gameService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @BeforeEach
    void beforeEach() {
        insertUser("me");
        insertUser("other");
        insertTeam("sui");
        insertTeam("ger");
        insertGroup("a", null);
        SecurityHelper.mockUserLogin(authService, "me");
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, points," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', 0, ?, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertTeam(String id) {
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at) values (?, ?, ?, ?, now(), now())",
                id, id, id, id
        );
    }

    private void insertGroup(String id, String deletedAt) {
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at, deleted_at)" +
                        " values (?, ?, false, 0, now(), now(), ?)",
                id, "Gruppe " + id, deletedAt
        );
    }

    private void insertGame(String id, String group, String deletedAt) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at," +
                        " deleted_at) values (?, ?, 'sui', 'ger', '2026-06-11 18:00:00', now(), now(), ?)",
                id, group, deletedAt
        );
    }

    private void insertResult(String game, int home, int guest, String updatedAt) {
        jdbcTemplate.update(
                "insert into score (id, game_id, score_team_home, score_team_guest, created_at, updated_at)" +
                        " values (?, ?, ?, ?, now(), ?)",
                "result-" + game, game, home, guest, updatedAt
        );
        jdbcTemplate.update("update game set result_id = ? where id = ?", "result-" + game, game);
    }

    private void insertBet(String user, String game, int home, int guest, int joker, String updatedAt) {
        insertBet(user, game, home, guest, joker, updatedAt, null);
    }

    private void insertBet(
            String user, String game, int home, int guest, int joker, String updatedAt, String deletedAt
    ) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at," +
                        " updated_at, deleted_at) values (?, ?, ?, ?, ?, ?, now(), ?, ?)",
                user + "-" + game, user, game, home, guest, joker, updatedAt, deletedAt
        );
    }

    private String betOf(String game) {
        return objectMapper.writeValueAsString(
                gameService.list().stream().filter(g -> g.id().equals(game)).findFirst().orElseThrow().bet()
        );
    }

    @Test
    @DisplayName("list() - should show the user's bet with its points breakdown, items without points as null")
    void showsScoredBet() throws JSONException {
        insertGame("g1", "a", null);
        insertResult("g1", 1, 0, "2026-06-12 10:00:00");
        insertBet("other", "g1", 1, 0, 1, "2026-06-10 10:00:00");
        insertBet("me", "g1", 3, 0, 2, "2026-06-10 10:00:00");

        JSONAssert.assertEquals("""
                {
                  "id": "me-g1", "gameId": "g1", "scoreTeamHome": 3, "scoreTeamGuest": 0, "joker": 2,
                  "points": {
                    "correctWinner": 5, "correctGoalsHome": null, "correctGoalsGuest": 2, "correctGoalsTotal": null,
                    "joker": 2, "total": 14
                  }
                }
                """, betOf("g1"), true);
    }

    @Test
    @DisplayName("list() - should show an exact bet with every item of its points breakdown")
    void showsExactBet() throws JSONException {
        insertGame("g1", "a", null);
        insertResult("g1", 2, 1, "2026-06-12 10:00:00");
        insertBet("me", "g1", 2, 1, 1, "2026-06-10 10:00:00");

        JSONAssert.assertEquals("""
                {
                  "correctWinner": 5, "correctGoalsHome": 2, "correctGoalsGuest": 2, "correctGoalsTotal": 1,
                  "joker": 1, "total": 10
                }
                """, objectMapper.readTree(betOf("g1")).get("points").toString(), true);
    }

    @Test
    @DisplayName("list() - should show a bet on a game without result without points")
    void showsOpenBet() throws JSONException {
        insertGame("g1", "a", null);
        insertBet("me", "g1", 2, 1, 1, "2026-06-10 10:00:00");

        JSONAssert.assertEquals("""
                {
                  "id": "me-g1", "gameId": "g1", "scoreTeamHome": 2, "scoreTeamGuest": 1, "joker": 1, "points": null
                }
                """, betOf("g1"), true);
    }

    @Test
    @DisplayName("list() - should not show the bets of other users")
    void hidesOtherBets() {
        insertGame("g1", "a", null);
        insertBet("other", "g1", 2, 1, 1, "2026-06-10 10:00:00");

        assertThat(gameService.list()).extracting("bet").containsOnlyNulls().hasSize(1);
    }

    @Test
    @DisplayName("list() - should fail without a login even if there are no games")
    void failsWithoutLoginAndGames() {
        SecurityHelper.mockNoLogin(authService);

        assertThatThrownBy(() -> gameService.list()).isExactlyInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("list(), getGame(String), getGroup(String) - should fail without a login when there is a game")
    void failsWithoutLogin() {
        SecurityHelper.mockNoLogin(authService);
        insertGame("g1", "a", null);

        assertThatThrownBy(() -> gameService.list()).isExactlyInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> gameService.getGame("g1")).isExactlyInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> groupService.getGroup("a")).isExactlyInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("getGroup(String) - should show the percentages, the latest change dates and the joker quota")
    void showsGroup() throws JSONException {
        insertGroup("b", null);
        insertGame("g1", "a", null);
        insertGame("g2", "a", null);
        insertGame("g3", "a", null);
        insertGame("g4", "a", "2026-06-01 10:00:00");
        insertGame("g5", "b", null);
        insertResult("g1", 2, 1, "2026-06-12 10:00:00");
        insertBet("me", "g1", 2, 1, 2, "2026-06-10 10:00:00");
        insertBet("me", "g2", 2, 1, 3, "2026-06-10 11:00:00");
        insertBet("me", "g4", 2, 1, 2, "2026-06-10 09:00:00", "2026-06-10 09:30:00");
        insertBet("me", "g5", 2, 1, 2, "2026-06-10 12:00:00");
        insertBet("other", "g3", 2, 1, 3, "2026-06-10 13:00:00");

        JSONAssert.assertEquals("""
                {
                  "id": "a", "name": "Gruppe a", "isKnockout": false, "percentage": 75.0, "percentageResult": 25.0,
                  "lastSavedAt": "2026-06-10T11:00:00", "lastSavedAtResult": "2026-06-12T10:00:00",
                  "jokerQuota": {
                    "remainingDoubleJokers": 7, "remainingTripleJokers": 5, "doubleJokerLimit": 10,
                    "tripleJokerLimit": 6
                  },
                  "games": [{"id": "g1"}, {"id": "g2"}, {"id": "g3"}, {"id": "g4"}]
                }
                """, objectMapper.writeValueAsString(groupService.getGroup("a")), false);
    }

    @Test
    @DisplayName("getGroup(String) - should show a group without games to a visitor with the full joker quota")
    void showsEmptyGroupWithoutLogin() throws JSONException {
        SecurityHelper.mockNoLogin(authService);

        JSONAssert.assertEquals("""
                {
                  "id": "a", "name": "Gruppe a", "isKnockout": false, "percentage": 0.0, "percentageResult": 0.0,
                  "lastSavedAt": null, "lastSavedAtResult": null, "games": [],
                  "jokerQuota": {
                    "remainingDoubleJokers": 10, "remainingTripleJokers": 6, "doubleJokerLimit": 10,
                    "tripleJokerLimit": 6
                  }
                }
                """, objectMapper.writeValueAsString(groupService.getGroup("a")), true);
    }

    @Test
    @DisplayName("getOverview() - should count active bets and games overall, and all games of a group on its card")
    void showsOverview() throws JSONException {
        insertGroup("b", null);
        insertGroup("gone", "2026-06-01 10:00:00");
        insertGame("g1", "a", null);
        insertGame("g2", "a", "2026-06-01 10:00:00");
        insertGame("g3", "b", null);
        insertGame("g4", "b", null);
        insertGame("g5", "b", null);
        insertGame("g6", "gone", null);
        insertResult("g1", 2, 1, "2026-06-12 10:00:00");
        insertBet("me", "g1", 2, 1, 1, "2026-06-10 10:00:00");
        insertBet("me", "g6", 2, 1, 1, "2026-06-10 10:00:00");
        insertBet("me", "g3", 2, 1, 1, "2026-06-10 10:00:00", "2026-06-10 11:00:00");
        insertBet("other", "g4", 2, 1, 1, "2026-06-10 10:00:00");

        JSONAssert.assertEquals("""
                {
                  "percentage": 50.0,
                  "percentageResult": 25.0,
                  "groups": [
                    {"id": "a", "percentage": 50.0, "percentageResult": 50.0},
                    {"id": "b", "percentage": 33.33333333333333, "percentageResult": 0.0}
                  ]
                }
                """, objectMapper.writeValueAsString(groupService.getOverview()), false);
    }

    @Test
    @DisplayName("getOverview() - should fail without a login")
    void failsOverviewWithoutLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertThatThrownBy(() -> groupService.getOverview()).isExactlyInstanceOf(NotLoggedInException.class);
    }
}

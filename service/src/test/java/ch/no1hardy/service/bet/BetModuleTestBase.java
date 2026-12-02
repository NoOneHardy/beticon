package ch.no1hardy.service.bet;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class BetModuleTestBase {
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected GameLookup gameLookup;

    @MockitoBean
    protected GameService gameService;

    @MockitoBean
    protected GroupService groupService;

    @MockitoBean
    protected AuthService authService;

    @BeforeEach
    void insertUsersAndGames() {
        List.of("me", "other").forEach(this::insertUser);
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                        " values ('sui', 'n', 's', 'f', now(), now())"
        );
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values ('a', 'Gruppe A', false, 0, now(), now())"
        );
        List.of("g1", "g2", "g3").forEach(this::insertGame);
    }

    @AfterEach
    void deleteEverything() {
        List.of("bet", "game", "`beticon-group`", "team", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, points," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', 0, ?, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertGame(String id) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, 'a', 'sui', 'sui', now(), now(), now())",
                id
        );
    }

    protected void insertBet(String user, String game, int home, int guest, int joker) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at," +
                        " updated_at) values (?, ?, ?, ?, ?, ?, now(), now())",
                user + "-" + game, user, game, home, guest, joker
        );
    }

    protected void delete(String betId) {
        jdbcTemplate.update("update bet set deleted_at = now() where id = ?", betId);
    }

    protected List<String> betsOf(String user) {
        return jdbcTemplate.queryForList(
                "select concat(game_id, ' ', score_team_home, ':', score_team_guest, ' x', joker) from bet" +
                        " where user_id = ? order by game_id",
                String.class, user
        );
    }
}

package ch.no1hardy.service.scoring;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.service.RankingNotificationService;
import ch.no1hardy.service.service.UserLookup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class ScoringModuleTestBase {
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected BetService betService;

    @MockitoBean
    protected GameLookup gameLookup;

    @MockitoBean
    protected UserLookup userLookup;

    @MockitoBean
    protected RankingNotificationService rankingNotificationService;

    private final List<BetInfo> bets = new ArrayList<>();

    @BeforeEach
    void insertUsersAndGames() {
        List.of("me", "other", "idle").forEach(this::insertUser);
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                        " values ('sui', 'n', 's', 'f', now(), now())"
        );
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values ('a', 'Gruppe A', false, 0, now(), now())"
        );
        List.of("g1", "g2").forEach(this::insertGame);
    }

    @BeforeEach
    void findInsertedBetsByUser() {
        when(betService.getBetsOfUsers(any())).thenAnswer(call -> {
            Collection<String> userIds = call.getArgument(0);
            return bets.stream().filter(bet -> userIds.contains(bet.userId())).toList();
        });
    }

    @AfterEach
    void deleteEverything() {
        bets.clear();
        List.of("bet", "game", "`beticon-group`", "team", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0)",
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

    protected BetInfo insertBet(String user, String game, int home, int guest, int joker) {
        String id = user + "-" + game;
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at," +
                        " updated_at) values (?, ?, ?, ?, ?, ?, now(), now())",
                id, user, game, home, guest, joker
        );
        BetInfo bet = new BetInfo(id, user, game, new Scoreline(home, guest), joker);
        bets.add(bet);
        return bet;
    }

    protected void storePoints(BetInfo bet, Integer points) {
        jdbcTemplate.update("insert into bet_points values (?, ?)", bet.id(), points);
    }

    protected void storeTotal(String user, int total, Integer lastReviewed) {
        jdbcTemplate.update("insert into user_points values (?, ?, ?)", user, total, lastReviewed);
    }

    protected Integer pointsOf(BetInfo bet) {
        return jdbcTemplate.query(
                "select points from bet_points where bet_id = ?",
                rows -> rows.next() ? (Integer) rows.getObject(1) : null, bet.id()
        );
    }
}

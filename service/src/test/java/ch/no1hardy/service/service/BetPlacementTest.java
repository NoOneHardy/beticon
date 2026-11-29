package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.service.BetPlacementService;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.bet.domain.BetPlaceException;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.bet.web.BetReq;
import ch.no1hardy.service.game.web.BetRes;
import ch.no1hardy.service.game.GroupRes;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class BetPlacementTest {
    @Autowired
    private BetPlacementService service;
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

    private void insertGame(String id, String group, LocalDateTime timestamp, String deletedAt) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at," +
                        " deleted_at) values (?, ?, 'sui', 'ger', ?, now(), now(), ?)",
                id, group, timestamp, deletedAt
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

    private final LocalDateTime tomorrow = LocalDateTime.now().plusDays(1);
    private final LocalDateTime yesterday = LocalDateTime.now().minusDays(1);

    private List<String> betsOf(String user) {
        entityManager.flush();
        return jdbcTemplate.queryForList(
                "select concat(game_id, ' ', score_team_home, ':', score_team_guest, ' x', joker) from bet" +
                        " where user_id = ? order by game_id",
                String.class, user
        );
    }

    @Test
    @DisplayName("uploadBet() - should store the user's bet and answer with it")
    void placesBet() {
        insertGame("g1", "a", tomorrow, null);

        BetRes bet = service.uploadBet("g1", new BetReq("g1", 2, 1, 2)).bet();

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
        assertThat(bet).isEqualTo(new BetRes(bet.id(), "g1", 2, 1, 2, null));
    }

    @Test
    @DisplayName("uploadBet() - should count a missing score as 0 and an unknown joker as 1")
    void completesBet() {
        insertGame("g1", "a", tomorrow, null);

        service.uploadBet("g1", new BetReq("g1", null, 1, 7));

        assertThat(betsOf("me")).containsExactly("g1 0:1 x1");
    }

    @Test
    @DisplayName("uploadBet() - should replace the user's bet and leave the bets of other users alone")
    void replacesBet() {
        insertGame("g1", "a", tomorrow, null);
        insertBet("me", "g1", 2, 1, 2, "2026-06-10 10:00:00");
        insertBet("other", "g1", 3, 3, 1, "2026-06-10 10:00:00");

        BetRes bet = service.uploadBet("g1", new BetReq("g1", 0, 0, 1)).bet();

        assertThat(betsOf("me")).containsExactly("g1 0:0 x1");
        assertThat(betsOf("other")).containsExactly("g1 3:3 x1");
        assertThat(bet.id()).isNotEqualTo("me-g1");
    }

    @Test
    @DisplayName("uploadBet() - should remove the user's bet when the goals are blank")
    void removesBet() {
        insertGame("g1", "a", tomorrow, null);
        insertBet("me", "g1", 2, 1, 2, "2026-06-10 10:00:00");

        assertThat(service.uploadBet("g1", new BetReq("g1", null, null, 1)).bet()).isNull();

        assertThat(betsOf("me")).isEmpty();
    }

    @Test
    @DisplayName("uploadBet() - should leave the bet untouched on negative goals, a missing joker or a game with a result")
    void skipsBet() {
        insertGame("g1", "a", tomorrow, null);
        insertBet("me", "g1", 2, 1, 2, "2026-06-10 10:00:00");
        insertGame("g2", "a", tomorrow, null);
        insertResult("g2", 2, 1, "2026-06-10 10:00:00");

        assertThat(service.uploadBet("g1", new BetReq("g1", -1, 1, 1)).bet().id()).isEqualTo("me-g1");
        service.uploadBet("g1", new BetReq("g1", 1, 1, null));
        service.uploadBet("g2", new BetReq("g2", 1, 1, 1));

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("uploadBet() - should reject a game that has started, an unknown game and a missing login")
    void rejectsBet() {
        insertGame("g1", "a", yesterday, null);
        BetReq bet = new BetReq("g1", 1, 1, 1);

        assertThatThrownBy(() -> service.uploadBet("g1", bet)).isInstanceOf(BetPlaceException.class)
                .hasMessage("Game g1 has already started")
                .extracting("displayMessage").isEqualTo("Dieses Spiel hat bereits begonnen");
        assertThatThrownBy(() -> service.uploadBet("g2", bet)).isInstanceOf(NotFoundException.class)
                .hasMessage("Game g2 not found")
                .extracting("displayMessage").isEqualTo("Spiel 'g2' nicht gefunden");

        SecurityHelper.mockNoLogin(authService);
        assertThatThrownBy(() -> service.uploadBet("g2", bet)).isExactlyInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("uploadBet() - should reject a tie in a knockout group, even without a joker")
    void rejectsKnockoutTie() {
        insertGame("g1", "a", tomorrow, null);
        jdbcTemplate.update("update `beticon-group` set is_knockout = true");

        assertThatThrownBy(() -> service.uploadBet("g1", new BetReq("g1", 1, 1, 1)))
                .isInstanceOf(KnockoutTieException.class)
                .hasMessage("Game g1 is in a knockout group and cannot end in a tie")
                .extracting("displayMessage")
                .isEqualTo("Spiel 'g1' ist in einer K.O.-Gruppe und kann nicht unentschieden enden");
        assertThatThrownBy(() -> service.uploadBet("g1", new BetReq("g1", null, 0, 1)))
                .isInstanceOf(KnockoutTieException.class);
        assertThatThrownBy(() -> service.uploadBet("g1", new BetReq("g1", 1, 1, null)))
                .isInstanceOf(KnockoutTieException.class);
    }

    @Test
    @DisplayName("uploadBet() - should leave the bet untouched on negative goals in a knockout group, level ones included")
    void skipsNegativeKnockoutTie() {
        insertGame("g1", "a", tomorrow, null);
        jdbcTemplate.update("update `beticon-group` set is_knockout = true");
        insertBet("me", "g1", 2, 1, 2, "2026-06-10 10:00:00");

        service.uploadBet("g1", new BetReq("g1", -1, -1, 1));

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("updateBets() - should place the valid bets on the active games of the group and answer with it")
    void placesBetsOfGroup() {
        insertGroup("b", null);
        insertGame("g1", "a", tomorrow, null);
        insertGame("g2", "a", tomorrow, null);
        insertGame("g3", "a", tomorrow, "2026-06-10 10:00:00");
        insertGame("g4", "b", tomorrow, null);

        GroupRes group = service.updateBets(
                "a", List.of(
                        new BetReq("g1", 1, 0, 2), new BetReq("g2", -1, 0, 1), new BetReq("g3", 1, 0, 1),
                        new BetReq("g4", 1, 0, 1)
                )
        );

        assertThat(betsOf("me")).containsExactly("g1 1:0 x2");
        assertThat(group.percentage()).isEqualTo(33.33333333333333);
        assertThat(group.jokerQuota().remainingDoubleJokers()).isEqualTo(9);
        assertThat(group.games().getFirst().bet().scoreTeamHome()).isEqualTo(1);
    }

    @Test
    @DisplayName("updateBets() - should skip invalid bets before checking their game, and remove blank ones")
    void skipsInvalidBetsOfGroup() {
        insertGame("g1", "a", yesterday, null);
        insertGame("g2", "a", tomorrow, null);
        insertBet("me", "g2", 2, 1, 2, "2026-06-10 10:00:00");

        service.updateBets(
                "a", List.of(
                        new BetReq("g1", -1, 0, 1), new BetReq("g1", 0, -1, 1), new BetReq("g1", 1, 0, null),
                        new BetReq("g2", null, null, 1)
                )
        );

        assertThat(betsOf("me")).isEmpty();
    }

    @Test
    @DisplayName("updateBets() - should reject a started game, a knockout tie and an unknown group")
    void rejectsBetsOfGroup() {
        insertGame("g1", "a", yesterday, null);
        insertGame("g2", "a", tomorrow, null);

        assertThatThrownBy(() -> service.updateBets("a", List.of(new BetReq("g1", 1, 0, 1))))
                .isInstanceOf(BetPlaceException.class)
                .extracting("displayMessage").isEqualTo("Eines der Spiele hat bereits begonnen.");
        assertThatThrownBy(() -> service.updateBets("x", List.of())).isInstanceOf(NotFoundException.class)
                .hasMessage("Group x not found");

        jdbcTemplate.update("update `beticon-group` set is_knockout = true");
        entityManager.clear();
        assertThatThrownBy(() -> service.updateBets("a", List.of(new BetReq("g2", 1, 1, 1))))
                .isInstanceOf(KnockoutTieException.class)
                .extracting("displayMessage")
                .isEqualTo("Diese Gruppe ist eine K.O.-Phase. Spiele können nicht unentschieden enden.");
    }
}

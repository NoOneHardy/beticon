package ch.no1hardy.service;

import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.game.web.GameReq;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.preferences.PreferenceStore;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
class GameNotificationFlowTest {
    @Autowired
    private GameService gameService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @MockitoBean
    private AuthService authService;
    @MockitoSpyBean
    private LeaderboardService leaderboardService;
    @MockitoSpyBean
    private PreferenceStore preferenceStore;

    @BeforeEach
    void beforeEach() {
        // as in a web request, where the session stays open until the response is written
        TransactionSynchronizationManager
                .bindResource(
                        entityManagerFactory, new EntityManagerHolder(entityManagerFactory.createEntityManager())
                );
        insertUser("me");
        SecurityHelper.mockUserLogin(authService, "me");
        insertTeam("sui", "Schweiz");
        insertTeam("fra", "Frankreich");
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values ('a', 'Gruppe A', false, 0, now(), now())"
        );
    }

    @AfterEach
    void afterEach() {
        EntityManagerHolder holder = (EntityManagerHolder) TransactionSynchronizationManager
                .unbindResource(entityManagerFactory);
        holder.getEntityManager().close();
        jdbcTemplate.update("delete from notification");
        jdbcTemplate.update("delete from preference");
        jdbcTemplate.update("delete from bet");
        jdbcTemplate.update("update game set result_id = null");
        jdbcTemplate.update("delete from score");
        jdbcTemplate.update("delete from game");
        jdbcTemplate.update("delete from `beticon-group`");
        jdbcTemplate.update("delete from team");
        jdbcTemplate.update("delete from `beticon-user`");
    }

    private void openNewSession() {
        EntityManagerHolder holder = (EntityManagerHolder) TransactionSynchronizationManager
                .unbindResource(entityManagerFactory);
        holder.getEntityManager().close();
        TransactionSynchronizationManager
                .bindResource(
                        entityManagerFactory, new EntityManagerHolder(entityManagerFactory.createEntityManager())
                );
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, email_verified_at, application_reviewed_at," +
                        " user_application_status)" +
                        " select ?, now(), now(), ?, 'A', 'B', 'pw', ?, 0, now(), now(), ?",
                id, id + "@example.com", id, 1
        );
    }

    private void insertTeam(String id, String name) {
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at) values (?, ?, ?, ?, now(), now())",
                id, name, id, id
        );
    }

    private void insertGame(String id) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, 'a', 'sui', 'fra', '2026-06-11 18:00:00', now(), now())",
                id
        );
    }

    private void insertBet(String user, String game, int home, int guest) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at, updated_at)" +
                        " values (?, ?, ?, ?, ?, 1, now(), now())",
                user + "-" + game, user, game, home, guest
        );
    }

    private List<String> notificationsOf(String user) {
        return jdbcTemplate.queryForList(
                "select concat(type, ' ', route, ': ', content) from notification where user_id = ? order by created_at",
                String.class, user
        );
    }

    @Test
    @DisplayName("create(GameReq) - should notify every user with the names of the teams")
    void notifiesNewGame() {
        insertUser("other");

        String id = gameService.create(new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", "sui", "fra")).id();

        String expected = "NEW_GAME /bets/a/" + id +
                ": Am 11.6.26 spielt Frankreich gegen Schweiz. Gib jetzt deinen Tipp ab.";
        assertThat(notificationsOf("me")).containsExactly(expected);
        assertThat(notificationsOf("other")).containsExactly(expected);
    }

    @Test
    @DisplayName("uploadResult() - should tell an entered, a modified and a removed result apart, but not a corrected one, and skip invalid goals")
    void notifiesResultChanges() {
        insertGame("g1");
        String result = "NEW_RESULT /bets/a/g1: Das Resultat vom 11.6.26 - Schweiz gegen Frankreich - ";

        gameService.uploadResult("g1", new ResultReq("g1", 2, 1));
        assertThat(notificationsOf("me")).containsExactly(result + "ist nun verfügbar.");
        gameService.uploadResult("g1", new ResultReq("g1", 3, 1));
        assertThat(notificationsOf("me")).containsExactly(result + "ist nun verfügbar.");

        jdbcTemplate.update("update score set created_at = ?", LocalDateTime.now().minusMinutes(6));
        openNewSession();
        gameService.uploadResult("g1", new ResultReq("g1", 2, 0));
        gameService.uploadResult("g1", new ResultReq("g1", -1, 0));
        assertThat(notificationsOf("me"))
                .containsExactly(result + "ist nun verfügbar.", result + "wurde aktualisiert.");

        gameService.uploadResult("g1", new ResultReq("g1", null, null));
        assertThat(notificationsOf("me")).containsExactly(
                result + "ist nun verfügbar.", result + "wurde aktualisiert.", result + "wurde entfernt."
        );
        assertThat(jdbcTemplate.queryForList("select title from notification order by created_at", String.class))
                .containsExactly("Resultat verfügbar", "Resultat aktualisiert", "Resultat entfernt");
    }

    @Test
    @DisplayName("uploadResult() - should tell nobody who opted out about a corrected, a modified and a removed result")
    void respectsOptOutOnResultChanges() {
        insertUser("other");
        insertGame("g1");
        insertBet("other", "g1", 2, 1);
        gameService.uploadResult("g1", new ResultReq("g1", 2, 1));
        jdbcTemplate.update("delete from notification");
        jdbcTemplate.update("delete from preference");
        for (String type : List.of("NEW_RESULT", "RANKING_UPDATE")) {
            jdbcTemplate.update(
                    "insert into preference (user_id, preference_key, preference_value) values ('me', ?, 'false')",
                    "notifications.IN_APP." + type
            );
        }
        gameService.uploadResult("g1", new ResultReq("g1", 2, 0));
        jdbcTemplate.update("update score set created_at = ?", LocalDateTime.now().minusMinutes(6));
        openNewSession();

        gameService.uploadResult("g1", new ResultReq("g1", 0, 3));
        gameService.uploadResult("g1", new ResultReq("g1", null, null));

        assertThat(notificationsOf("me")).isEmpty();
        assertThat(notificationsOf("other")).hasSize(3);
    }

    @Test
    @DisplayName("uploadResult() - should notify about the result before the change of the ranking")
    void notifiesRankingChange() {
        insertUser("other");
        insertGame("g1");
        insertBet("other", "g1", 2, 1);

        gameService.uploadResult("g1", new ResultReq("g1", 2, 1));

        assertThat(notificationsOf("me")).satisfiesExactly(
                result -> assertThat(result).startsWith("NEW_RESULT"),
                ranking -> assertThat(ranking)
                        .isEqualTo(
                                "RANKING_UPDATE /leaderboard: Schade, du bist in der Rangliste um 1 Platz abgestiegen."
                        )
        );
        assertThat(notificationsOf("other")).hasSize(1);
    }

    @Test
    @DisplayName("updateResults() - should notify about the ranking change of each result, not of all together")
    void notifiesRankingChangeOfEachResult() {
        insertUser("other");
        insertGame("g1");
        insertGame("g2");
        insertBet("other", "g1", 2, 1);
        insertBet("me", "g2", 2, 1);

        groupService.updateResults("a", List.of(new ResultReq("g1", 2, 1), new ResultReq("g2", 2, 1)));

        assertThat(notificationsOf("me")).satisfiesExactly(
                first -> assertThat(first).startsWith("NEW_RESULT /bets/a/g1"),
                down -> assertThat(down).endsWith("Schade, du bist in der Rangliste um 1 Platz abgestiegen."),
                second -> assertThat(second).startsWith("NEW_RESULT /bets/a/g2"),
                up -> assertThat(up).endsWith("Gratuliere, du bist in der Rangliste um 1 Platz aufgestiegen.")
        );
    }

    @Test
    @DisplayName("updateResults() - should answer with the results just entered")
    void answersWithEnteredResults() {
        insertGame("g1");
        insertGame("g2");
        insertBet("me", "g1", 2, 1);

        var group = groupService.updateResults("a", List.of(new ResultReq("g1", 2, 1)));

        assertThat(group.percentageResult()).isEqualTo(50.0);
        assertThat(group.lastSavedAtResult()).isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.MINUTES));
        assertThat(group.games().getFirst().result().scoreTeamHome()).isEqualTo(2);
        assertThat(group.games().getFirst().bet().points().total()).isEqualTo(10);

        group = groupService.updateResults("a", List.of(new ResultReq("g1", null, 3)));

        assertThat(group.games().getFirst().result().scoreTeamHome()).isZero();
        assertThat(group.games().getFirst().result().scoreTeamGuest()).isEqualTo(3);
        assertThat(group.games().getFirst().bet().points().total()).isEqualTo(1);

        group = groupService.updateResults("a", List.of(new ResultReq("g1", null, null)));

        assertThat(group.lastSavedAtResult()).isNull();
        assertThat(group.games().getFirst().result()).isNull();
        assertThat(group.games().getFirst().bet().points()).isNull();
    }

    @Test
    @DisplayName("uploadResult() - should keep the result and the points when notifying fails")
    void keepsResultWhenNotifyingFails() {
        insertUser("other");
        insertGame("g1");
        insertBet("me", "g1", 2, 1);
        doThrow(new IllegalStateException("notification failed")).when(preferenceStore).getValues(any(), any());

        assertDoesNotThrow(() -> gameService.uploadResult("g1", new ResultReq("g1", 2, 1)));

        verify(preferenceStore, times(2)).getValues(any(), any());
        assertThat(notificationsOf("me")).isEmpty();
        assertThat(jdbcTemplate.queryForList("select score_team_home from score", Integer.class)).containsExactly(2);
        assertThat(jdbcTemplate.queryForList("select points from bet_points", Integer.class)).containsExactly(10);
    }

    @Test
    @DisplayName("uploadResult() - should notify about a removed result before the change of the ranking")
    void notifiesRankingChangeOfRemovedResult() {
        insertUser("other");
        insertGame("g1");
        insertBet("other", "g1", 2, 1);
        gameService.uploadResult("g1", new ResultReq("g1", 2, 1));
        jdbcTemplate.update("delete from notification");

        gameService.uploadResult("g1", new ResultReq("g1", null, null));

        assertThat(notificationsOf("me")).satisfiesExactly(
                result -> assertThat(result).endsWith("wurde entfernt."),
                ranking -> assertThat(ranking)
                        .endsWith("Gratuliere, du bist in der Rangliste um 1 Platz aufgestiegen.")
        );
        assertThat(notificationsOf("other")).singleElement().asString().endsWith("wurde entfernt.");
    }

    @Test
    @DisplayName("updateResults() - should store, score and notify nothing when one of the results is refused")
    void dropsEverythingWhenAResultIsRefused() {
        insertGame("g1");
        insertGame("g2");
        insertBet("me", "g1", 2, 1);
        jdbcTemplate.update("update `beticon-group` set is_knockout = true");

        assertThrows(
                KnockoutTieException.class,
                () -> groupService.updateResults("a", List.of(new ResultReq("g1", 2, 1), new ResultReq("g2", 1, 1)))
        );

        assertThat(jdbcTemplate.queryForList("select id from score")).isEmpty();
        assertThat(jdbcTemplate.queryForList("select points from bet_points", Integer.class)).isEmpty();
        assertThat(notificationsOf("me")).isEmpty();
    }

    @Test
    @DisplayName("uploadResult() - should keep the result and the points when the ranking fails")
    void keepsResultWhenRankingFails() {
        insertGame("g1");
        insertBet("me", "g1", 2, 1);
        doThrow(new IllegalStateException("ranking failed")).when(leaderboardService).getLeaderboard();

        assertDoesNotThrow(() -> gameService.uploadResult("g1", new ResultReq("g1", 2, 1)));

        assertThat(jdbcTemplate.queryForList("select points from bet_points", Integer.class)).containsExactly(10);
        assertThat(notificationsOf("me")).singleElement().asString().startsWith("NEW_RESULT");
    }
}

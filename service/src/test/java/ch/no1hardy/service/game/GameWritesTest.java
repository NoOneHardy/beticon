package ch.no1hardy.service.game;

import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.game.service.GameResponseBuilder;
import ch.no1hardy.service.game.web.GameReq;
import ch.no1hardy.service.game.web.GroupReq;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.Group;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.team.TeamRes;
import org.mockito.InOrder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GameWritesTest extends GameModuleTestBase {
    private static final Map<String, String> NAMES = Map.of("sui", "Schweiz", "ger", "Deutschland");

    @TestConfiguration
    static class Listener {
        final List<ResultChanged> events = new ArrayList<>();
        boolean fails;

        @EventListener
        void on(ResultChanged event) {
            events.add(event);
            if (fails) throw new IllegalStateException("rescoring failed");
        }
    }

    @Autowired
    private GameService gameService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private Listener listener;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private GameResponseBuilder responses;

    @BeforeEach
    void beforeEach() {
        listener.events.clear();
        listener.fails = false;
        SecurityHelper.mockUserLogin(authService, "admin");
        when(userLookup.getActiveUserIds()).thenReturn(List.of("me", "other"));
        when(teamService.getTeamsById(any())).thenAnswer(call -> {
            List<String> known = new ArrayList<>(List.of("sui", "ger"));
            known.retainAll(call.getArgument(0));
            return known.stream().collect(
                    Collectors.toMap(id -> id, id -> new TeamRes(id, NAMES.get(id), id, id))
            );
        });
        for (String team : List.of("sui", "ger")) {
            jdbcTemplate.update(
                    "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                            " values (?, 'n', 's', 'f', now(), now())",
                    team
            );
        }
        insertGroup("a", false);
        insertGroup("ko", true);
        insertGame("g1", "a");
        insertGame("g2", "a");
        insertGame("g3", "ko");
        insertGame("g4", "ko");
    }

    @AfterEach
    void afterEach() {
        jdbcTemplate.update("update game set result_id = null");
        jdbcTemplate.update("delete from score");
        jdbcTemplate.update("delete from game");
        jdbcTemplate.update("delete from `beticon-group`");
        jdbcTemplate.update("delete from team");
    }

    private void insertGroup(String id, boolean isKnockout) {
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values (?, ?, ?, 0, now(), now())",
                id, "Gruppe " + id, isKnockout
        );
    }

    private void insertGame(String id, String group) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, ?, 'sui', 'ger', '2026-06-11 18:00:00', now(), now())",
                id, group
        );
    }

    private List<String> storedResults() {
        return jdbcTemplate.queryForList(
                "select concat(game.id, ' ', score_team_home, ':', score_team_guest) from game" +
                        " join score on score.id = game.result_id order by game.id",
                String.class
        );
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    private ResultReq result(String game, Integer home, Integer guest) {
        return new ResultReq(game, home, guest);
    }

    @Test
    @DisplayName("uploadResult() - should store, correct and remove the result and announce each change")
    void storesResult() {
        gameService.uploadResult("g1", result("g1", 2, null));
        assertThat(storedResults()).containsExactly("g1 2:0");
        String resultId = jdbcTemplate.queryForObject("select id from score", String.class);
        assertThat(listener.events).containsExactly(new ResultChanged("g1", resultId, ResultChange.FIRST_ENTRY));

        listener.events.clear();
        gameService.uploadResult("g1", result("g1", 1, 3));
        assertThat(storedResults()).containsExactly("g1 1:3");
        assertThat(listener.events).containsExactly(new ResultChanged("g1", resultId, ResultChange.CORRECTION));

        listener.events.clear();
        jdbcTemplate.update("update score set created_at = ?", LocalDateTime.now().minusMinutes(6));
        gameService.uploadResult("g1", result("g1", 1, 2));
        assertThat(listener.events).containsExactly(new ResultChanged("g1", resultId, ResultChange.MODIFICATION));

        listener.events.clear();
        gameService.uploadResult("g1", result("g1", null, null));
        assertThat(count("score")).isZero();
        assertThat(listener.events).containsExactly(new ResultChanged("g1", resultId, ResultChange.REMOVAL));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -2})
    @DisplayName("uploadResult() - should leave the result untouched on negative goals, a negative knockout tie included")
    void skipsNegativeGoals(int goals) {
        gameService.uploadResult("g3", result("g3", 2, 1));
        listener.events.clear();

        gameService.uploadResult("g3", result("g3", goals, -1));
        gameService.uploadResult("g3", result("g3", goals, null));
        groupService.updateResults("a", List.of(result("g1", goals, 1)));

        assertThat(storedResults()).containsExactly("g3 2:1");
        assertThat(listener.events).isEmpty();
    }

    @Test
    @DisplayName("uploadResult() - should reject a tie in a knockout group, also one with a missing score, but not a removal")
    void rejectsKnockoutTie() {
        gameService.uploadResult("g3", result("g3", 2, 1));

        assertThatThrownBy(() -> gameService.uploadResult("g3", result("g3", 1, 1)))
                .isInstanceOf(KnockoutTieException.class)
                .hasMessage("Game g3 is in a knockout group and cannot end in a tie");
        assertThatThrownBy(() -> gameService.uploadResult("g3", result("g3", null, 0)))
                .isInstanceOf(KnockoutTieException.class);
        assertThat(storedResults()).containsExactly("g3 2:1");

        gameService.uploadResult("g3", result("g3", null, null));
        assertThat(storedResults()).isEmpty();
    }

    @Test
    @DisplayName("uploadResult() - should reject an unknown game")
    void rejectsUnknownGame() {
        assertThatThrownBy(() -> gameService.uploadResult("x", result("x", 1, 1)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Game x not found");
    }

    @Test
    @DisplayName("uploadResult() - should keep the previous result when a listener fails")
    void rollsBackResult() {
        gameService.uploadResult("g1", result("g1", 2, 1));
        listener.fails = true;

        assertThatThrownBy(() -> gameService.uploadResult("g1", result("g1", 3, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(storedResults()).containsExactly("g1 2:1");
    }

    @Test
    @DisplayName("updateResults() - should store every result and answer with their change date")
    void storesResultsOfGroup() {
        GroupRes group = groupService
                .updateResults("a", List.of(result("g1", 2, 1), result("g2", 0, 0), result("g3", 1, 0)));

        assertThat(storedResults()).containsExactly("g1 2:1", "g2 0:0");
        assertThat(group.percentageResult()).isEqualTo(100.0);
        assertThat(group.lastSavedAtResult()).isNotNull();
    }

    @Test
    @DisplayName("updateResults() - should store no result when one of them is refused")
    void rollsBackResultsOfGroup() {
        assertThatThrownBy(
                () -> groupService.updateResults("ko", List.of(result("g3", 2, 1), result("g4", 1, 1)))
        ).isInstanceOf(KnockoutTieException.class)
                .extracting("displayMessage")
                .isEqualTo("Diese Gruppe ist eine K.O.-Phase. Spiele können nicht unentschieden enden.");

        assertThat(storedResults()).isEmpty();
    }

    @Test
    @DisplayName("create(GameReq) - should store the game, notify about it and answer with it")
    void createsGame() {
        BetGameRes res = gameService.create(new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", "sui", "ger"));

        assertThat(
                jdbcTemplate
                        .queryForMap("select group_id, team_home_id, team_guest_id from game where id = ?", res.id())
        ).isEqualTo(Map.of("group_id", "a", "team_home_id", "sui", "team_guest_id", "ger"));
        assertThat(res.teamHome().team().id()).isEqualTo("sui");
        verify(notificationService).sendOrLogFailure(
                List.of(
                        new NotificationMessage(
                                List.of("me", "other"), NotificationType.NEW_GAME, "Neues Spiel!",
                                "Am 11.6.26 spielt Deutschland gegen Schweiz. Gib jetzt deinen Tipp ab.",
                                "/bets/a/" + res.id(), Optional.empty()
                        )
                )
        );
    }

    @Test
    @DisplayName("uploadResult() - should notify about an entered and a corrected result before announcing it")
    void notifiesResult() {
        doAnswer(call -> {
            assertThat(listener.events).isEmpty();
            return null;
        }).when(notificationService).sendOrLogFailure(any());

        gameService.uploadResult("g1", result("g1", 2, 1));
        String resultId = jdbcTemplate.queryForObject("select id from score", String.class);
        NotificationMessage message = new NotificationMessage(
                List.of("me", "other"), NotificationType.NEW_RESULT, "Resultat verfügbar",
                "Das Resultat vom 11.6.26 - Schweiz gegen Deutschland - ist nun verfügbar.", "/bets/a/g1",
                Optional.of(resultId)
        );
        verify(notificationService).sendOrLogFailure(List.of(message));
        verify(notificationService, never()).withdrawOrLogFailure(any());

        listener.events.clear();
        gameService.uploadResult("g1", result("g1", 3, 1));
        InOrder inOrder = inOrder(notificationService);
        inOrder.verify(notificationService).withdrawOrLogFailure(resultId);
        inOrder.verify(notificationService).sendOrLogFailure(List.of(message));
    }

    @Test
    @DisplayName("uploadResult() - should keep the result when the notification about it cannot be built")
    void keepsResultWhenNotificationFails() {
        doThrow(new IllegalStateException("no recipients")).when(userLookup).getActiveUserIds();

        gameService.uploadResult("g1", result("g1", 2, 1));

        assertThat(storedResults()).containsExactly("g1 2:1");
        assertThat(listener.events).hasSize(1);
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("create(GameReq) - should keep the game and answer with it when the notification about it cannot be built")
    void keepsGameWhenNotificationFails() {
        doThrow(new IllegalStateException("no recipients")).when(userLookup).getActiveUserIds();

        BetGameRes res = gameService.create(new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", "sui", "ger"));

        assertThat(res.id()).isNotNull();
        assertThat(count("game")).isEqualTo(5);
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("uploadResult() - should not notify about a removed, skipped or refused result")
    void staysQuietWithoutNewResult() {
        gameService.uploadResult("g1", result("g1", null, null));
        gameService.uploadResult("g1", result("g1", -1, 0));
        assertThatThrownBy(() -> gameService.uploadResult("g3", result("g3", 1, 1)))
                .isInstanceOf(KnockoutTieException.class);

        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("create(GameReq) - should store nothing when a later step fails")
    void rollsBackGame() {
        doThrow(new IllegalStateException("response failed")).when(responses).toDto(any(Game.class));

        GameReq req = new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", "sui", "ger");
        assertThatThrownBy(() -> gameService.create(req)).isInstanceOf(IllegalStateException.class);

        assertThat(count("game")).isEqualTo(4);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"unknown", ""})
    @DisplayName("create(GameReq) - should fail on an unknown team or group as on a missing one, without notifying")
    void rejectsUnknownReference(String unknown) {
        LocalDateTime timestamp = LocalDateTime.of(2026, 6, 11, 18, 0);
        List<GameReq> requests = List.of(
                new GameReq(timestamp, "a", unknown, "ger"),
                new GameReq(timestamp, "a", "sui", unknown),
                new GameReq(timestamp, unknown, "sui", "ger")
        );

        for (GameReq req : requests) {
            assertThatThrownBy(() -> gameService.create(req)).hasMessageContaining("Validation failed for classes");
        }

        assertThat(count("game")).isEqualTo(4);
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("create(GroupReq) - should store the group and answer with it")
    void createsGroup() {
        GroupRes res = groupService.create(new GroupReq("Finale", true, 3, "final.png"));

        assertThat(res.name()).isEqualTo("Finale");
        assertThat(
                jdbcTemplate.queryForMap(
                        "select name, is_knockout, `sort-order`, thumbnail from `beticon-group`" +
                                " where id = ?",
                        res.id()
                )
        ).containsValues("Finale", true, 3, "final.png");
    }

    @Test
    @DisplayName("create(GroupReq) - should store nothing when a later step fails")
    void rollsBackGroup() {
        doThrow(new IllegalStateException("response failed")).when(responses).toDto(any(Group.class));

        assertThatThrownBy(() -> groupService.create(new GroupReq("Finale", true, 3, null)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(count("`beticon-group`")).isEqualTo(2);
    }

    @Test
    @DisplayName("updateResults() - should announce only the results that changed, by the home or the guest goals")
    void announcesChangedResultsOnly() {
        groupService.updateResults("a", List.of(result("g1", 2, 1), result("g2", 2, 1)));
        listener.events.clear();

        groupService.updateResults("a", List.of(result("g1", 2, 1), result("g2", 3, 1)));
        groupService.updateResults("a", List.of(result("g1", 2, 0), result("g2", 3, 1)));

        assertThat(listener.events).extracting(ResultChanged::gameId).containsExactly("g2", "g1");
    }

    @Test
    @DisplayName("updateResults() - should treat a result entered over a deleted one as a first entry")
    void treatsEntryOverDeletedResultAsFirstEntry() {
        groupService.updateResults("a", List.of(result("g1", 2, 1)));
        jdbcTemplate.update("update score set deleted_at = now()");
        listener.events.clear();

        groupService.updateResults("a", List.of(result("g1", 2, 1)));

        String resultId = jdbcTemplate.queryForObject("select id from score where deleted_at is null", String.class);
        assertThat(listener.events).containsExactly(new ResultChanged("g1", resultId, ResultChange.FIRST_ENTRY));
    }

    @Test
    @DisplayName("updateResults() - should answer with the change date of a corrected result")
    void answersWithChangeDateOfCorrection() {
        groupService.updateResults("a", List.of(result("g1", 2, 1)));
        LocalDateTime longAgo = LocalDateTime.of(2026, 6, 11, 20, 0);
        jdbcTemplate.update("update score set updated_at = ?", longAgo);

        GroupRes group = groupService.updateResults("a", List.of(result("g1", 3, 1)));

        assertThat(group.lastSavedAtResult()).isAfter(longAgo);
    }

    @Test
    @DisplayName("updateResults() - should accept an unchanged tie in a group that became a knockout group later")
    void acceptsUnchangedKnockoutTie() {
        groupService.updateResults("a", List.of(result("g1", 1, 1)));
        jdbcTemplate.update("update `beticon-group` set is_knockout = true where id = 'a'");

        groupService.updateResults("a", List.of(result("g1", 1, 1), result("g2", 2, 1)));

        assertThat(storedResults()).containsExactly("g1 1:1", "g2 2:1");
    }
}

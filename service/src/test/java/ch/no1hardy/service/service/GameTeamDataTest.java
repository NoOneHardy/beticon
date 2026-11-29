package ch.no1hardy.service.service;

import ch.no1hardy.service.front.game.GameReq;
import ch.no1hardy.service.model.game.GameRepository;
import ch.no1hardy.service.model.notification.Notification;
import ch.no1hardy.service.model.notification.NotificationRepository;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.json.JSONException;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * The Team data in Game and Group responses and in notifications, on the real database. The rows are inserted by SQL,
 * so the fixtures don't depend on how the entities reference each other.
 */
@SpringBootTest
@Transactional
class GameTeamDataTest {
    @Autowired
    private GameService gameService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CurrentUserService currentUserService;
    @MockitoBean
    private GlobalDataService globalDataService;

    @BeforeEach
    void beforeEach() {
        User user = new User();
        user.setUsername("no1hardy");
        user.setPassword("password");
        user.setEmail("hardy@example.com");
        user.setFirstname("Hardy");
        user.setLastname("Tester");
        user = userRepository.save(user);
        when(currentUserService.getLoggedInUser()).thenReturn(Optional.of(user));

        insertTeam("sui", "Schweiz", null);
        insertTeam("ger", "Deutschland", null);
        insertTeam("fra", "Frankreich", LocalDateTime.of(2026, 6, 1, 12, 0));
    }

    private void insertTeam(String id, String name, LocalDateTime deletedAt) {
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at, deleted_at)" +
                        " values (?, ?, ?, ?, now(), now(), ?)",
                id, name, id.toUpperCase(), id + ".png", deletedAt
        );
    }

    private void insertGroup(String id, boolean isKnockout, String thumbnail) {
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, thumbnail, created_at, updated_at)" +
                        " values (?, ?, ?, 0, ?, now(), now())",
                id, "Gruppe " + id, isKnockout, thumbnail
        );
    }

    private void insertGame(String id, String group, String home, String guest) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, ?, ?, ?, '2026-06-11 18:00:00', now(), now())",
                id, group, home, guest
        );
    }

    private void insertResult(String game, int home, int guest) {
        jdbcTemplate.update(
                "insert into score (id, game_id, score_team_home, score_team_guest, created_at, updated_at)" +
                        " values (?, ?, ?, ?, now(), now())",
                "result-" + game, game, home, guest
        );
        jdbcTemplate.update("update game set result_id = ? where id = ?", "result-" + game, game);
    }

    private void assertJson(Object actual, String expected) throws JSONException {
        JSONAssert.assertEquals(expected, objectMapper.writeValueAsString(actual), true);
    }

    @Test
    @DisplayName("list() - should show both teams with their previous games, home games first")
    void showsTeamsWithPreviousGames() throws JSONException {
        insertGroup("a", false, null);
        insertGroup("ko", true, null);
        insertGame("g1", "a", "fra", "sui");
        insertResult("g1", 1, 2);
        insertGame("g2", "a", "sui", "ger");
        insertResult("g2", 3, 0);
        insertGame("g3", "ko", "sui", "ger");
        insertResult("g3", 4, 0);
        insertGame("g4", "a", "ger", "sui");

        var games = gameService.list().stream().filter(game -> game.id().equals("g4")).toList();

        String sui = "\"id\": \"sui\", \"name\": \"Schweiz\", \"shortName\": \"SUI\", \"flag\": \"sui.png\"";
        String ger = "\"id\": \"ger\", \"name\": \"Deutschland\", \"shortName\": \"GER\", \"flag\": \"ger.png\"";
        String fra = "\"id\": \"fra\", \"name\": \"Frankreich\", \"shortName\": \"FRA\", \"flag\": \"fra.png\"";
        String g1 = """
                {"id": "g1", "teamHome": {%s}, "teamGuest": {%s}, "group": "Gruppe a",
                 "result": {"id": "result-g1", "gameId": null, "scoreTeamHome": 1, "scoreTeamGuest": 2}}
                """.formatted(fra, sui);
        String g2 = """
                {"id": "g2", "teamHome": {%s}, "teamGuest": {%s}, "group": "Gruppe a",
                 "result": {"id": "result-g2", "gameId": null, "scoreTeamHome": 3, "scoreTeamGuest": 0}}
                """.formatted(sui, ger);
        assertJson(games, """
                [{
                  "id": "g4", "timestamp": "2026-06-11T18:00:00", "groupId": "a", "groupName": "Gruppe a",
                  "result": null, "bet": null,
                  "teamHome": {%s, "previousGames": [%s]},
                  "teamGuest": {%s, "previousGames": [%s, %s]}
                }]
                """.formatted(ger, g2, sui, g2, g1));
    }

    @Test
    @DisplayName("getGroup(String) - should show the teams of every game")
    void showsTeamsInGroup() {
        insertGroup("a", false, null);
        insertGame("g1", "a", "sui", "ger");
        insertGame("g2", "a", "fra", "sui");

        var games = groupService.getGroup("a").games();

        assertThat(games).extracting(game -> game.teamHome().team().name())
                .containsExactlyInAnyOrder("Schweiz", "Frankreich");
        assertThat(games).extracting(game -> game.teamGuest().team().name())
                .containsExactlyInAnyOrder("Deutschland", "Schweiz");
    }

    @Test
    @DisplayName("getGroup(String) - should show previous opponents that play in no game of the group")
    void showsPreviousOpponentsOfOtherGroups() {
        insertGroup("a", false, null);
        insertGroup("b", false, null);
        insertGame("g1", "a", "fra", "sui");
        insertResult("g1", 1, 2);
        insertGame("g2", "b", "sui", "ger");

        var game = groupService.getGroup("b").games().getFirst();

        assertThat(game.teamHome().previousGames()).singleElement()
                .satisfies(previous -> assertThat(previous.teamHome().name()).isEqualTo("Frankreich"));
    }

    @Test
    @DisplayName("getCardGroups() - should show the flag of every team once, or the thumbnail of a knockout group")
    void showsThumbnails() {
        insertGroup("a", false, "ignored.png");
        insertGame("g1", "a", "sui", "ger");
        insertGame("g2", "a", "ger", "fra");
        insertGame("g5", "a", "fra", "ger");
        insertGroup("ko1", true, "final.png");
        insertGame("g3", "ko1", "sui", "ger");
        insertGroup("ko2", true, null);
        insertGame("g4", "ko2", "ger", "sui");

        var thumbnails = groupService.getCardGroups();

        assertThat(thumbnails).filteredOn(group -> group.id().equals("a")).singleElement()
                .satisfies(group -> assertThat(group.thumbnail()).containsExactly("sui.png", "ger.png", "fra.png"));
        assertThat(thumbnails).filteredOn(group -> group.id().equals("ko1")).singleElement()
                .satisfies(group -> assertThat(group.thumbnail()).containsExactly("final.png"));
        assertThat(thumbnails).filteredOn(group -> group.id().equals("ko2")).singleElement()
                .satisfies(group -> assertThat(group.thumbnail()).containsExactly("ger.png", "sui.png"));
    }

    @Test
    @DisplayName("create(GameReq) - should create a game between the requested teams and notify with their names")
    void createsGame() {
        insertGroup("a", false, null);

        var game = gameService.create(new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", "sui", "fra"));

        assertThat(game.teamHome().team().id()).isEqualTo("sui");
        assertThat(game.teamGuest().team().id()).isEqualTo("fra");
        assertThat(jdbcTemplate.queryForMap("select team_home_id, team_guest_id from game where id = ?", game.id()))
                .containsEntry("team_home_id", "sui").containsEntry("team_guest_id", "fra");
        assertThat(notificationRepository.findAll()).extracting(Notification::getContent)
                .containsExactly("Am 11.6.26 spielt Frankreich gegen Schweiz. Gib jetzt deinen Tipp ab.");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"unknown", ""})
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("create(GameReq) - should fail on an unknown team as on a missing one")
    void rejectsUnknownTeam(String teamHome) {
        try {
            insertGroup("a", false, null);

            GameReq req = new GameReq(LocalDateTime.of(2026, 6, 11, 18, 0), "a", teamHome, "sui");

            assertThatThrownBy(() -> gameService.create(req))
                    .isInstanceOf(TransactionSystemException.class)
                    .hasMessage("Could not commit JPA transaction");
        } finally {
            jdbcTemplate.update("delete from team");
            jdbcTemplate.update("delete from `beticon-group`");
            jdbcTemplate.update("delete from `beticon-user`");
        }
    }

    @Test
    @DisplayName("notifyUsersNewResult(Game) - should name both teams")
    void notifiesNewResult() {
        insertGroup("a", false, null);
        insertGame("g1", "a", "sui", "fra");

        notificationService.notifyUsersNewResult(gameRepository.findById("g1").orElseThrow());

        assertThat(notificationRepository.findAll()).extracting(Notification::getContent)
                .containsExactly("Das Resultat vom 11.6.26 - Schweiz gegen Frankreich - ist nun verfügbar.");
    }
}

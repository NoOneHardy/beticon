package ch.no1hardy.service.game.web;

import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ch.no1hardy.service.team.TeamRes;
import java.util.List;
import ch.no1hardy.service.game.BetGameRes;
import org.springframework.test.web.servlet.RequestBuilder;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.exception.BetPlaceException;
import ch.no1hardy.service.front.game.BetReq;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GameControllerTest extends ApiTestBase {
    private static final String GAME_JSON = """
            {
              "id": "game-1",
              "timestamp": "2026-06-11T18:00:00",
              "teamHome": {
                "id": "sui", "name": "Schweiz", "shortName": "SUI", "flag": "sui.png",
                "previousGames": [{
                  "id": "game-0",
                  "teamHome": {"id": "sui", "name": "Schweiz", "shortName": "SUI", "flag": "sui.png"},
                  "teamGuest": {"id": "ger", "name": "Deutschland", "shortName": "GER", "flag": "ger.png"},
                  "result": {"id": "result-0", "gameId": null, "scoreTeamHome": 3, "scoreTeamGuest": 0},
                  "group": "Gruppe A"
                }]
              },
              "teamGuest": {
                "id": "ger", "name": "Deutschland", "shortName": "GER", "flag": "ger.png", "previousGames": []
              },
              "result": {"id": "result-1", "gameId": "game-1", "scoreTeamHome": 2, "scoreTeamGuest": 1},
              "bet": {
                "id": "bet-1", "gameId": "game-1", "scoreTeamHome": 1, "scoreTeamGuest": 0, "joker": 2,
                "points": {
                  "correctWinner": 5, "correctGoalsHome": null, "correctGoalsGuest": null, "correctGoalsTotal": null,
                  "joker": 2, "total": 10
                }
              },
              "groupId": "group-a",
              "groupName": "Gruppe A"
            }
            """;

    private static BetGameRes game() {
        TeamRes sui = new TeamRes("sui", "Schweiz", "SUI", "sui.png");
        TeamRes ger = new TeamRes("ger", "Deutschland", "GER", "ger.png");
        ScoreRes previousResult = new ScoreRes("result-0", null, 3, 0);
        PointsBreakdownRes points = new PointsBreakdownRes(5, null, null, null, 2, 10);
        return new BetGameRes(
                "game-1",
                LocalDateTime.of(2026, 6, 11, 18, 0),
                new ExtendedTeamRes(
                        sui, List.of(new PreviousGameRes("game-0", sui, ger, previousResult, "Gruppe A"))
                ),
                new ExtendedTeamRes(ger, List.of()),
                new ScoreRes("result-1", "game-1", 2, 1),
                new BetRes("bet-1", "game-1", 1, 0, 2, points),
                "group-a",
                "Gruppe A"
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /game - parses the create game request sent by the admin frontend")
    void parsesCreateGameRequest() throws Exception {
        mockMvc.perform(
                post("/game")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "timestamp": "2026-06-11T16:00:00.000Z",
                                  "group": "group-a",
                                  "teamHome": "team-sui",
                                  "teamGuest": "team-ger"
                                }
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<GameReq> captor = ArgumentCaptor.forClass(GameReq.class);
        verify(gameService).create(captor.capture());
        GameReq forwarded = captor.getValue();
        assertEquals(LocalDateTime.of(2026, 6, 11, 16, 0), forwarded.timestamp());
        assertEquals("group-a", forwarded.group());
        assertEquals("team-sui", forwarded.teamHome());
        assertEquals("team-ger", forwarded.teamGuest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /game/{id}/result - parses the result request")
    void parsesResultRequest() throws Exception {
        mockMvc.perform(
                put("/game/game-1/result")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"game": "game-1", "scoreTeamHome": 2, "scoreTeamGuest": 1}
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<ResultReq> captor = ArgumentCaptor.forClass(ResultReq.class);
        verify(gameService).uploadResult(eq("game-1"), captor.capture());
        ResultReq forwarded = captor.getValue();
        assertEquals("game-1", forwarded.game());
        assertEquals(2, forwarded.scoreTeamHome());
        assertEquals(1, forwarded.scoreTeamGuest());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - parses the bet request")
    void parsesBetRequest() throws Exception {
        mockMvc.perform(
                put("/game/game-1/bet")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"game": "game-1", "scoreTeamHome": 0, "scoreTeamGuest": 3, "joker": 2}
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<BetReq> captor = ArgumentCaptor.forClass(BetReq.class);
        verify(betPlacementService).uploadBet(eq("game-1"), captor.capture());
        BetReq forwarded = captor.getValue();
        assertEquals("game-1", forwarded.game());
        assertEquals(0, forwarded.scoreTeamHome());
        assertEquals(3, forwarded.scoreTeamGuest());
        assertEquals(2, forwarded.joker());
    }

    private MockHttpServletRequestBuilder createGame() {
        return post("/game")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"timestamp": "2026-06-11T18:00:00", "group": "group-a", "teamHome": "sui", "teamGuest": "ger"}
                        """);
    }

    private MockHttpServletRequestBuilder uploadResult() {
        return put("/game/game-1/result")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"game": "game-1", "scoreTeamHome": 2, "scoreTeamGuest": 1}
                        """);
    }

    private MockHttpServletRequestBuilder uploadBet() {
        return put("/game/game-1/bet")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"game": "game-1", "scoreTeamHome": 1, "scoreTeamGuest": 0, "joker": 2}
                        """);
    }

    private void assertAnswersWithGame(RequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                "{\"data\": %s, \"globalData\": null}".formatted(GAME_JSON), JsonCompareMode.STRICT
                        )
                );
    }

    private void assertRefused(RequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isForbidden());

        verifyNoInteractions(gameService, betPlacementService);
    }

    @Test
    @WithMockUser
    @DisplayName("GET /game - answers with the games")
    void answersWithGames() throws Exception {
        when(gameService.list()).thenReturn(List.of(game()));

        mockMvc.perform(get("/game"))
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                "{\"data\": [%s], \"globalData\": null}".formatted(GAME_JSON), JsonCompareMode.STRICT
                        )
                );
    }

    @Test
    @WithMockUser
    @DisplayName("GET /game - shows a game without result and bet")
    void answersWithOpenGame() throws Exception {
        when(gameService.list())
                .thenReturn(List.of(new BetGameRes("game-1", null, null, null, null, null, null, null)));

        mockMvc.perform(get("/game"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": [{
                            "id": "game-1", "timestamp": null, "teamHome": null, "teamGuest": null, "result": null,
                            "bet": null, "groupId": null, "groupName": null
                          }],
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /game - answers with the created game")
    void answersWithCreatedGame() throws Exception {
        when(gameService.create(any())).thenReturn(game());

        assertAnswersWithGame(createGame());
    }

    @Test
    @WithMockUser
    @DisplayName("POST /game - refuses a user who is not an admin")
    void refusesCreateForUser() throws Exception {
        assertRefused(createGame());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /game/{id}/result - answers with the game")
    void answersToResult() throws Exception {
        when(gameService.uploadResult(any(), any())).thenReturn(game());

        assertAnswersWithGame(uploadResult());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /game/{id}/result - answers a tie in a knockout group with a bad request")
    void answersToKnockoutTie() throws Exception {
        when(gameService.uploadResult(any(), any())).thenThrow(new KnockoutTieException("tie", "Unentschieden"));

        mockMvc.perform(uploadResult())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("tie"))
                .andExpect(jsonPath("$.displayMessage").value("Unentschieden"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /game/{id}/result - answers an unknown game with not found")
    void answersToUnknownGame() throws Exception {
        when(gameService.uploadResult(any(), any())).thenThrow(new NotFoundException("missing", "Nicht gefunden"));

        mockMvc.perform(uploadResult())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("missing"))
                .andExpect(jsonPath("$.displayMessage").value("Nicht gefunden"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/result - refuses a user who is not an admin")
    void refusesResultForUser() throws Exception {
        assertRefused(uploadResult());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - answers with the game")
    void answersToBet() throws Exception {
        when(betPlacementService.uploadBet(any(), any())).thenReturn(game());

        assertAnswersWithGame(uploadBet());
    }

    @Test
    @DisplayName("PUT /game/{id}/bet - refuses a visitor who is not logged in")
    void refusesBetWithoutLogin() throws Exception {
        assertRefused(uploadBet());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - answers a game that has started with a bad request")
    void answersToBetOnStartedGame() throws Exception {
        when(betPlacementService.uploadBet(any(), any()))
                .thenThrow(new BetPlaceException("started", "Bereits begonnen"));

        mockMvc.perform(uploadBet())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("started"))
                .andExpect(jsonPath("$.displayMessage").value("Bereits begonnen"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - takes missing values as null")
    void parsesIncompleteBetRequest() throws Exception {
        mockMvc.perform(put("/game/game-1/bet").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        verify(betPlacementService).uploadBet("game-1", new BetReq(null, null, null, null));
    }
}

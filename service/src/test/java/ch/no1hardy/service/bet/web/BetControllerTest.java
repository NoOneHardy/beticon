package ch.no1hardy.service.bet.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.bet.domain.BetPlaceException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static ch.no1hardy.service.game.web.GameResponses.GAME_JSON;
import static ch.no1hardy.service.game.web.GameResponses.GROUP_JSON;
import static ch.no1hardy.service.game.web.GameResponses.game;
import static ch.no1hardy.service.game.web.GameResponses.group;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class BetControllerTest extends ApiTestBase {
    private MockHttpServletRequestBuilder uploadBet() {
        return put("/game/game-1/bet")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"game": "game-1", "scoreTeamHome": 1, "scoreTeamGuest": 0, "joker": 2}
                        """);
    }

    private MockHttpServletRequestBuilder updateBets() {
        return put("/group/group-a/bets").contentType(MediaType.APPLICATION_JSON).content("[]");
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

    private void assertAnswersWithGroup(RequestBuilder request) throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                "{\"data\": %s, \"globalData\": null}".formatted(GROUP_JSON), JsonCompareMode.STRICT
                        )
                );
    }

    private void assertRefused(RequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isForbidden());

        verifyNoInteractions(gameService, groupService, betPlacementService);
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

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - takes missing values as null")
    void parsesIncompleteBetRequest() throws Exception {
        mockMvc.perform(put("/game/game-1/bet").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        verify(betPlacementService).uploadBet("game-1", new BetReq(null, null, null, null));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /game/{id}/bet - answers with the game")
    void answersToBet() throws Exception {
        when(betPlacementService.uploadBet(any(), any())).thenReturn(game());

        assertAnswersWithGame(uploadBet());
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
    @DisplayName("PUT /game/{id}/bet - refuses a visitor who is not logged in")
    void refusesBetWithoutLogin() throws Exception {
        assertRefused(uploadBet());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /group/{id}/bets - parses the list of bets sent by the group view")
    void parsesBetListRequest() throws Exception {
        mockMvc.perform(
                put("/group/group-a/bets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"game": "game-1", "scoreTeamHome": 1, "scoreTeamGuest": 1, "joker": 3},
                                  {"game": "game-2", "scoreTeamHome": null, "scoreTeamGuest": null, "joker": 1}
                                ]
                                """)
        )
                .andExpect(status().isOk());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BetReq>> captor = ArgumentCaptor.forClass(List.class);
        verify(betPlacementService).updateBets(eq("group-a"), captor.capture());
        List<BetReq> forwarded = captor.getValue();
        assertEquals(2, forwarded.size());
        assertEquals("game-1", forwarded.get(0).game());
        assertEquals(1, forwarded.get(0).scoreTeamHome());
        assertEquals(1, forwarded.get(0).scoreTeamGuest());
        assertEquals(3, forwarded.get(0).joker());
        assertEquals("game-2", forwarded.get(1).game());
        assertNull(forwarded.get(1).scoreTeamHome());
        assertNull(forwarded.get(1).scoreTeamGuest());
        assertEquals(1, forwarded.get(1).joker());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /group/{id}/bets - answers with the group")
    void answersToBets() throws Exception {
        when(betPlacementService.updateBets(any(), any())).thenReturn(group());

        assertAnswersWithGroup(updateBets());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /group/{id}/bets - answers a game that has started with a bad request")
    void answersToBetsOnStartedGame() throws Exception {
        when(betPlacementService.updateBets(any(), any()))
                .thenThrow(new BetPlaceException("started", "Bereits begonnen"));

        mockMvc.perform(updateBets())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("started"))
                .andExpect(jsonPath("$.displayMessage").value("Bereits begonnen"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("PUT /group/{id}/bets - refuses a visitor who is not logged in")
    void refusesBetsWithoutLogin() throws Exception {
        assertRefused(updateBets());
    }
}

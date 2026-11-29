package ch.no1hardy.service.game.web;

import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDateTime;
import ch.no1hardy.service.game.BetGameRes;
import org.springframework.test.web.servlet.RequestBuilder;
import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.exception.BetPlaceException;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.JokerQuota;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GroupControllerTest extends ApiTestBase {
    @Test
    @WithMockUser
    @DisplayName("GET /group/{id} - sends the joker quota under the glossary property names")
    void sendsJokerQuotaPropertyNames() throws Exception {
        JokerQuota jokerQuota = new JokerQuota(2, 1, 10, 6);
        when(groupService.getGroup("group-a")).thenReturn(
                new GroupRes(
                        "group-a",
                        null,
                        null,
                        null,
                        null,
                        null,
                        jokerQuota,
                        null,
                        null
                )
        );

        mockMvc.perform(get("/group/group-a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jokerQuota.remainingDoubleJokers").value(2))
                .andExpect(jsonPath("$.data.jokerQuota.remainingTripleJokers").value(1))
                .andExpect(jsonPath("$.data.jokerQuota.doubleJokerLimit").value(10))
                .andExpect(jsonPath("$.data.jokerQuota.tripleJokerLimit").value(6))
                .andExpect(jsonPath("$.data.availableJokers").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /group - parses the create group request sent by the admin frontend")
    void parsesCreateGroupRequest() throws Exception {
        mockMvc.perform(
                post("/group")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Gruppe A", "isKnockout": true, "order": 3, "thumbnail": null}
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<GroupReq> captor = ArgumentCaptor.forClass(GroupReq.class);
        verify(groupService).create(captor.capture());
        GroupReq forwarded = captor.getValue();
        assertEquals("Gruppe A", forwarded.name());
        assertEquals(true, forwarded.isKnockout());
        assertEquals(3, forwarded.order());
        assertNull(forwarded.thumbnail());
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
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /group/{id}/results - parses the list of results sent by the group view")
    void parsesResultListRequest() throws Exception {
        mockMvc.perform(
                put("/group/group-a/results")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"game": "game-1", "scoreTeamHome": 4, "scoreTeamGuest": 2}]
                                """)
        )
                .andExpect(status().isOk());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ResultReq>> captor = ArgumentCaptor.forClass(List.class);
        verify(groupService).updateResults(eq("group-a"), captor.capture());
        List<ResultReq> forwarded = captor.getValue();
        assertEquals(1, forwarded.size());
        assertEquals("game-1", forwarded.getFirst().game());
        assertEquals(4, forwarded.getFirst().scoreTeamHome());
        assertEquals(2, forwarded.getFirst().scoreTeamGuest());
    }

    private static final String GROUP_JSON = """
            {
              "id": "group-a",
              "name": "Gruppe A",
              "percentage": 50.0,
              "percentageResult": 25.0,
              "lastSavedAt": "2026-06-10T10:00:00",
              "lastSavedAtResult": "2026-06-12T10:00:00",
              "jokerQuota": {
                "remainingDoubleJokers": 2, "remainingTripleJokers": 1, "doubleJokerLimit": 10, "tripleJokerLimit": 6
              },
              "games": [{
                "id": "game-1", "timestamp": "2026-06-11T18:00:00", "teamHome": null, "teamGuest": null,
                "result": null, "bet": null, "groupId": "group-a", "groupName": "Gruppe A"
              }],
              "isKnockout": true
            }
            """;

    private static GroupRes group() {
        return new GroupRes(
                "group-a",
                "Gruppe A",
                50.0,
                25.0,
                LocalDateTime.of(2026, 6, 10, 10, 0),
                LocalDateTime.of(2026, 6, 12, 10, 0),
                new JokerQuota(2, 1, 10, 6),
                List.of(
                        new BetGameRes(
                                "game-1", LocalDateTime.of(2026, 6, 11, 18, 0), null, null, null, null, "group-a",
                                "Gruppe A"
                        )
                ),
                true
        );
    }

    private MockHttpServletRequestBuilder createGroup() {
        return post("/group")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Gruppe A", "isKnockout": true, "order": 3, "thumbnail": "final.png"}
                        """);
    }

    private MockHttpServletRequestBuilder updateBets() {
        return put("/group/group-a/bets").contentType(MediaType.APPLICATION_JSON).content("[]");
    }

    private MockHttpServletRequestBuilder updateResults() {
        return put("/group/group-a/results").contentType(MediaType.APPLICATION_JSON).content("[]");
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

        verifyNoInteractions(groupService, betPlacementService);
    }

    @Test
    @WithMockUser
    @DisplayName("GET /group - answers with the overview of the groups")
    void answersWithOverview() throws Exception {
        when(groupService.getOverview()).thenReturn(
                new OverviewRes(
                        50.0, 25.0,
                        List.of(new CardGroupRes("group-a", "Gruppe A", 75.0, 12.5, List.of("sui.png"), false, 1))
                )
        );

        mockMvc.perform(get("/group"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": {
                            "percentage": 50.0,
                            "percentageResult": 25.0,
                            "groups": [{
                              "id": "group-a", "name": "Gruppe A", "percentage": 75.0, "percentageResult": 12.5,
                              "thumbnail": ["sui.png"], "isKnockout": false, "order": 1
                            }]
                          },
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /group/{id} - answers with the group")
    void answersWithGroup() throws Exception {
        when(groupService.getGroup("group-a")).thenReturn(group());

        assertAnswersWithGroup(get("/group/group-a"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /group/all - answers with the options in the order of the service")
    void answersWithOptions() throws Exception {
        when(groupService.listOptions()).thenReturn(
                List.of(
                        new GroupOptionRes("group-b", "Gruppe B", false, 1, null),
                        new GroupOptionRes("group-a", "Finale", true, 2, "final.png")
                )
        );

        mockMvc.perform(get("/group/all"))
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                """
                                        {
                                          "data": [
                                            {"id": "group-b", "name": "Gruppe B", "isKnockout": false, "order": 1, "thumbnail": null},
                                            {"id": "group-a", "name": "Finale", "isKnockout": true, "order": 2, "thumbnail": "final.png"}
                                          ],
                                          "globalData": null
                                        }
                                        """,
                                JsonCompareMode.STRICT
                        )
                );
    }

    @Test
    @WithMockUser
    @DisplayName("GET /group/all - refuses a user who is not an admin")
    void refusesOptionsForUser() throws Exception {
        assertRefused(get("/group/all"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /group - answers with the created group")
    void answersWithCreatedGroup() throws Exception {
        when(groupService.create(any())).thenReturn(group());

        assertAnswersWithGroup(createGroup());
    }

    @Test
    @WithMockUser
    @DisplayName("POST /group - refuses a user who is not an admin")
    void refusesCreateForUser() throws Exception {
        assertRefused(createGroup());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /group/{id}/bets - answers with the group")
    void answersToBets() throws Exception {
        when(betPlacementService.updateBets(any(), any())).thenReturn(group());

        assertAnswersWithGroup(updateBets());
    }

    @Test
    @DisplayName("PUT /group/{id}/bets - refuses a visitor who is not logged in")
    void refusesBetsWithoutLogin() throws Exception {
        assertRefused(updateBets());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /group/{id}/results - answers with the group")
    void answersToResults() throws Exception {
        when(groupService.updateResults(any(), any())).thenReturn(group());

        assertAnswersWithGroup(updateResults());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /group/{id}/results - refuses a user who is not an admin")
    void refusesResultsForUser() throws Exception {
        assertRefused(updateResults());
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
}

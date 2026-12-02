package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.dashboard.DashboardData;
import ch.no1hardy.service.front.dashboard.GlobalStatistics;
import ch.no1hardy.service.front.dashboard.Statistics;
import ch.no1hardy.service.front.dashboard.UserSummary;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.leaderboard.RankingRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class DashboardControllerTest extends ApiTestBase {
    @Test
    @WithMockUser
    @DisplayName("GET /dashboard - answers with the leaderboard preview, the user's summary, both statistics and the games")
    void answersWithDashboard() throws Exception {
        when(dashboardService.getDashboard()).thenReturn(
                new DashboardData(
                        Arrays.asList(null, new RankingRes("u-1", "anna", null, 30, 2, 1), null),
                        new UserSummary(30, 1, 62.5, true),
                        new Statistics(7, 1, 2),
                        new GlobalStatistics(120, 4, 3),
                        List.of(new BetGameRes("game-1", null, null, null, null, null, null, null)),
                        List.of(new BetGameRes("game-2", null, null, null, null, null, null, null))
                )
        );

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": {
                            "leaderboardPreview": [
                              null,
                              {"id": "u-1", "username": "anna", "avatar": null, "points": 30,
                               "prevRanking": 2, "ranking": 1},
                              null
                            ],
                            "userSummary": {"points": 30, "ranking": 1, "percentage": 62.5, "isConfirmed": true},
                            "stats": {"totalGoalsBet": 7, "exactBets": 1, "wastedJokers": 2},
                            "globalStats": {"totalPoints": 120, "exactBets": 4, "wastedJokers": 3},
                            "upcomingGames": [{
                              "id": "game-1", "timestamp": null, "teamHome": null, "teamGuest": null,
                              "result": null, "bet": null, "groupId": null, "groupName": null
                            }],
                            "recentResults": [{
                              "id": "game-2", "timestamp": null, "teamHome": null, "teamGuest": null,
                              "result": null, "bet": null, "groupId": null, "groupName": null
                            }]
                          },
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /dashboard - answers with null for the ranking and confirmation of a user without them")
    void answersWithNullsForUnrankedUser() throws Exception {
        when(dashboardService.getDashboard()).thenReturn(
                new DashboardData(
                        List.of(),
                        new UserSummary(0, null, 0.0, null),
                        new Statistics(0, 0, 0),
                        new GlobalStatistics(0, 0, 0),
                        List.of(),
                        List.of()
                )
        );

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": {
                            "leaderboardPreview": [],
                            "userSummary": {"points": 0, "ranking": null, "percentage": 0.0, "isConfirmed": null},
                            "stats": {"totalGoalsBet": 0, "exactBets": 0, "wastedJokers": 0},
                            "globalStats": {"totalPoints": 0, "exactBets": 0, "wastedJokers": 0},
                            "upcomingGames": [],
                            "recentResults": []
                          },
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /dashboard - answers with status 401 and both messages when the logged-in user is unknown")
    void rejectsUnknownUser() throws Exception {
        when(dashboardService.getDashboard()).thenThrow(new NotLoggedInException());

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Not logged in"))
                .andExpect(jsonPath("$.displayMessage").value("Du bist nicht eingeloggt"));
    }

    @Test
    @DisplayName("GET /dashboard - rejects a request without a login, with 403")
    void rejectsWithoutLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isForbidden());

        verify(dashboardService, never()).getDashboard();
    }
}

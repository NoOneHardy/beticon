package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class LeaderboardControllerTest extends ApiTestBase {
    private static final RankingRes FIRST = new RankingRes("u-1", "anna", "/cdn/anna.png", 30, 2, 1);
    private static final RankingRes SECOND = new RankingRes("u-2", "ben", null, 20, 1, 2);

    @Test
    @WithMockUser
    @DisplayName("GET /leaderboard - answers with every ranking, the avatar as null when there is none")
    void answersWithLeaderboard() throws Exception {
        when(leaderboardService.getLeaderboard()).thenReturn(List.of(FIRST, SECOND));

        mockMvc.perform(get("/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": [
                            {"id": "u-1", "username": "anna", "avatar": "/cdn/anna.png", "points": 30,
                             "prevRanking": 2, "ranking": 1},
                            {"id": "u-2", "username": "ben", "avatar": null, "points": 20,
                             "prevRanking": 1, "ranking": 2}
                          ],
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /leaderboard/me - answers with the ranking above, the user's own and the one below, null where there is none")
    void answersWithUserLeaderboard() throws Exception {
        when(leaderboardService.getUserLeaderboard()).thenReturn(Arrays.asList(null, FIRST, SECOND));

        mockMvc.perform(get("/leaderboard/me"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": [
                            null,
                            {"id": "u-1", "username": "anna", "avatar": "/cdn/anna.png", "points": 30,
                             "prevRanking": 2, "ranking": 1},
                            {"id": "u-2", "username": "ben", "avatar": null, "points": 20,
                             "prevRanking": 1, "ranking": 2}
                          ],
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /leaderboard/me - answers with an empty list for a user who isn't on the Leaderboard")
    void answersWithEmptyUserLeaderboard() throws Exception {
        when(leaderboardService.getUserLeaderboard()).thenReturn(List.of());

        mockMvc.perform(get("/leaderboard/me"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"data": [], "globalData": null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @DisplayName("GET /leaderboard/me - answers with status 401 and both messages without a login")
    void rejectsUserLeaderboardWithoutLogin() throws Exception {
        when(leaderboardService.getUserLeaderboard()).thenThrow(new NotLoggedInException());

        mockMvc.perform(get("/leaderboard/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Not logged in"))
                .andExpect(jsonPath("$.displayMessage").value("Du bist nicht eingeloggt"));
    }
}

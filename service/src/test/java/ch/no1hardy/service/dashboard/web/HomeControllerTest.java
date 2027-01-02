package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.ApiTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.json.JsonCompareMode;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class HomeControllerTest extends ApiTestBase {
    @Test
    @DisplayName("GET /home - answers with the Jackpot, the players and the games, without a login")
    void answersWithHomeData() throws Exception {
        when(dashboardService.getHomeData()).thenReturn(new HomeRes(40, 4, 12, List.of(60, 40)));

        mockMvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                """
                                        {"data": {"jackpot": 40, "players": 4, "games": 12, "payoutShares": [60, 40]}, "globalData": null}
                                        """,
                                JsonCompareMode.STRICT
                        )
                );
    }
}

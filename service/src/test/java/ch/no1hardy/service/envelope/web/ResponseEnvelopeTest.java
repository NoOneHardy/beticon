package ch.no1hardy.service.envelope.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.notification.NotificationRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;

import java.util.List;

import static ch.no1hardy.service.notification.NotificationType.NEW_GAME;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ResponseEnvelopeTest extends ApiTestBase {
    private static final GlobalData GLOBAL_DATA = new GlobalData(
            "g-1", List.of(new NotificationRes("n-1", "Title", "Content", "/route", NEW_GAME))
    );

    @BeforeEach
    void buildGlobalData() {
        when(globalDataService.createGlobalData()).thenReturn(GLOBAL_DATA);
    }

    @Test
    @WithMockUser
    @DisplayName("should wrap the body in an envelope with the global data next to it")
    void wrapsBodyWithGlobalData() throws Exception {
        mockMvc.perform(delete("/notification/n-1"))
                .andExpect(status().isOk())
                .andExpect(
                        content().json(
                                """
                                        {
                                          "data": true,
                                          "globalData": {
                                            "id": "g-1",
                                            "notifications": [
                                              {"id": "n-1", "title": "Title", "content": "Content", "route": "/route", "type": "NEW_GAME"}
                                            ]
                                          }
                                        }
                                        """,
                                JsonCompareMode.STRICT
                        )
                );
    }
}

package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.front.preferences.NotificationPreferenceReq;
import ch.no1hardy.service.front.preferences.NotificationPreferenceRes;
import ch.no1hardy.service.model.notification.Channel;
import ch.no1hardy.service.model.notification.NotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class PreferencesControllerTest extends ApiTestBase {
    @Test
    @WithMockUser
    @DisplayName("PUT /preferences/notifications - parses the notification preferences sent by the settings page")
    void parsesNotificationPreferencesRequest() throws Exception {
        mockMvc.perform(
                put("/preferences/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"type": "NEW_GAME", "channel": "EMAIL", "selected": true},
                                  {"type": "NEW_RESULT", "channel": "IN_APP", "selected": false}
                                ]
                                """)
        )
                .andExpect(status().isOk());

        verify(preferencesService).updateNotificationPrefs(
                List.of(
                        new NotificationPreferenceReq(NotificationType.NEW_GAME, Channel.EMAIL, true),
                        new NotificationPreferenceReq(NotificationType.NEW_RESULT, Channel.IN_APP, false)
                )
        );
    }

    private static final List<NotificationPreferenceRes> PREFERENCES = List.of(
            new NotificationPreferenceRes(NotificationType.RANKING_UPDATE, Channel.IN_APP, false),
            new NotificationPreferenceRes(NotificationType.NEW_GAME, Channel.IN_APP, true)
    );

    private static final String PREFERENCES_JSON = """
            {
              "data": [
                {"type": "RANKING_UPDATE", "channel": "IN_APP", "selected": false},
                {"type": "NEW_GAME", "channel": "IN_APP", "selected": true}
              ],
              "globalData": null
            }
            """;

    private static final String EMPTY_JSON = """
            {"data": null, "globalData": null}
            """;

    private static MockHttpServletRequestBuilder putPreferences() {
        return put("/preferences/notifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        [{"type": "NEW_GAME", "channel": "IN_APP", "selected": true}]
                        """);
    }

    @Test
    @WithMockUser
    @DisplayName("GET /preferences/notifications - answers with the preferences in the order of the service")
    void answersWithPreferences() throws Exception {
        when(preferencesService.getNotificationPrefs()).thenReturn(Optional.of(PREFERENCES));

        mockMvc.perform(get("/preferences/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().json(PREFERENCES_JSON, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /preferences/notifications - answers with null when there is no user")
    void answersWithoutUser() throws Exception {
        when(preferencesService.getNotificationPrefs()).thenReturn(Optional.empty());

        mockMvc.perform(get("/preferences/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().json(EMPTY_JSON, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /preferences/notifications - answers with the updated preferences")
    void answersWithUpdatedPreferences() throws Exception {
        when(preferencesService.updateNotificationPrefs(any())).thenReturn(Optional.of(PREFERENCES));

        mockMvc.perform(putPreferences())
                .andExpect(status().isOk())
                .andExpect(content().json(PREFERENCES_JSON, JsonCompareMode.STRICT));
    }

    @Test
    @DisplayName("/preferences/notifications - refuses a request without a login")
    void refusesWithoutLogin() throws Exception {
        mockMvc.perform(get("/preferences/notifications")).andExpect(status().isForbidden());
        mockMvc.perform(putPreferences()).andExpect(status().isForbidden());

        verifyNoInteractions(preferencesService);
    }
}

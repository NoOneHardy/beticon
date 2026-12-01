package ch.no1hardy.service.notification.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.notification.domain.NotificationNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class NotificationControllerTest extends ApiTestBase {
    @Test
    @WithMockUser
    @DisplayName("DELETE /notification/{id} - marks the notification as read and answers with true")
    void marksAsRead() throws Exception {
        mockMvc.perform(delete("/notification/n-1"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"data": true, "globalData": null}
                        """, JsonCompareMode.STRICT));

        verify(notificationService).markNotificationAsRead("n-1");
    }

    @Test
    @WithMockUser
    @DisplayName("DELETE /notification/{id} - answers with status 404 and both messages for an unknown notification")
    void rejectsUnknown() throws Exception {
        doThrow(new NotificationNotFoundException("n-1")).when(notificationService).markNotificationAsRead("n-1");

        mockMvc.perform(delete("/notification/n-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Notification with id 'n-1' not found."))
                .andExpect(jsonPath("$.displayMessage").value("Benachrichtigung nicht gefunden."));
    }

    @Test
    @DisplayName("DELETE /notification/{id} - refuses a request without a login")
    void refusesWithoutLogin() throws Exception {
        mockMvc.perform(delete("/notification/n-1")).andExpect(status().isForbidden());

        verifyNoInteractions(notificationService);
    }
}

package ch.no1hardy.service.user.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.domain.Role;
import ch.no1hardy.service.user.domain.UserApplicationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationControllerTest extends ApiTestBase {
    private static UserRes reviewed(UserApplicationStatus status) {
        return new UserRes(
                "user-1", "no1hardy", "hardy@example.com", "Hardy", "Tester", 12, 7, "/cdn/avatar.png", Role.USER,
                LocalDateTime.of(2026, 6, 1, 12, 30, 15), null, status
        );
    }

    private static String reviewedJson(String status) {
        return """
                {
                  "data": {
                    "id": "user-1",
                    "username": "no1hardy",
                    "email": "hardy@example.com",
                    "firstname": "Hardy",
                    "lastname": "Tester",
                    "points": 12,
                    "lastReviewedPoints": 7,
                    "avatarUrl": "/cdn/avatar.png",
                    "role": "USER",
                    "applicationReviewedAt": "2026-06-01T12:30:15",
                    "emailVerifiedAt": null,
                    "userApplicationStatus": "%s"
                  }
                }
                """.formatted(status);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/user/{id}/confirm - answers with the approved user")
    void answersApproval() throws Exception {
        when(applicationService.approveUser("user-1")).thenReturn(reviewed(UserApplicationStatus.ACCEPTED));

        mockMvc.perform(get("/admin/user/user-1/confirm"))
                .andExpect(status().isOk())
                .andExpect(content().json(reviewedJson("ACCEPTED")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/user/{id}/deny - answers with the denied user")
    void answersDenial() throws Exception {
        when(applicationService.denyUser("user-1")).thenReturn(reviewed(UserApplicationStatus.DENIED));

        mockMvc.perform(get("/admin/user/user-1/deny"))
                .andExpect(status().isOk())
                .andExpect(content().json(reviewedJson("DENIED")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirm", "deny"})
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/user/{id}/... - answers with status 404 for an unknown user")
    void answersUnknownUser(String action) throws Exception {
        when(applicationService.approveUser("unknown")).thenThrow(new UserNotFoundException("unknown"));
        when(applicationService.denyUser("unknown")).thenThrow(new UserNotFoundException("unknown"));

        mockMvc.perform(get("/admin/user/unknown/" + action))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User ('unknown') not found."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirm", "deny"})
    @WithMockUser
    @DisplayName("GET /admin/user/{id}/... - rejects a user who is no admin")
    void rejectsNonAdmin(String action) throws Exception {
        mockMvc.perform(get("/admin/user/user-1/" + action)).andExpect(status().isForbidden());

        verifyNoInteractions(applicationService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirm", "deny"})
    @DisplayName("GET /admin/user/{id}/... - rejects a request without a login, with 403 (#554)")
    void rejectsAnonymous(String action) throws Exception {
        mockMvc.perform(get("/admin/user/user-1/" + action)).andExpect(status().isForbidden());

        verifyNoInteractions(applicationService);
    }
}

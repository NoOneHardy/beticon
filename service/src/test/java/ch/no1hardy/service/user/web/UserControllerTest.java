package ch.no1hardy.service.user.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.domain.Role;
import ch.no1hardy.service.user.domain.UserApplicationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerTest extends ApiTestBase {
    @Test
    @WithMockUser
    @DisplayName("PUT /user/me - should update current user when authenticated")
    void shouldUpdateCurrentUserWhenAuthenticated() throws Exception {
        UserReq dto = new UserReq(
                "No1HardyUpdated",
                "newsecurepassword",
                "silas@test.ch",
                "SilasUpdated",
                "HardyUpdated",
                null,
                null
        );

        UserRes res = new UserRes(
                "user-id-123",
                "No1HardyUpdated",
                null,
                "SilasUpdated",
                "HardyUpdated",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(profileService.update(any(UserReq.class))).thenReturn(res);

        mockMvc.perform(
                put("/user/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("user-id-123"))
                .andExpect(jsonPath("$.data.username").value("No1HardyUpdated"))
                .andExpect(jsonPath("$.data.firstname").value("SilasUpdated"))
                .andExpect(jsonPath("$.data.lastname").value("HardyUpdated"));

        ArgumentCaptor<UserReq> captor = ArgumentCaptor.forClass(UserReq.class);
        Mockito.verify(profileService, Mockito.times(1)).update(captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("No1HardyUpdated", forwarded.username());
        assertEquals("SilasUpdated", forwarded.firstname());
        assertEquals("HardyUpdated", forwarded.lastname());
        assertEquals("newsecurepassword", forwarded.password());
    }

    @Test
    @DisplayName("PUT /user/me - should reject the request when no user is authenticated, with 403 (#554)")
    void shouldRejectWhenNotAuthenticated() throws Exception {
        UserReq dto = new UserReq("No1HardyUpdated", null, null, null, null, null, null);

        mockMvc.perform(
                put("/user/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
        )
                .andExpect(status().isForbidden());

        Mockito.verify(profileService, Mockito.never()).update(any(UserReq.class));
    }

    @Test
    @DisplayName("POST /signup - parses the sign-up request")
    void parsesSignupRequest() throws Exception {
        mockMvc.perform(
                post("/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "no1hardy",
                                  "email": "hardy@example.com",
                                  "firstname": "Hardy",
                                  "lastname": "Tester",
                                  "password": "secret-password"
                                }
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<UserReq> captor = ArgumentCaptor.forClass(UserReq.class);
        verify(signupService).create(captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("no1hardy", forwarded.username());
        assertEquals("hardy@example.com", forwarded.email());
        assertEquals("Hardy", forwarded.firstname());
        assertEquals("Tester", forwarded.lastname());
        assertEquals("secret-password", forwarded.password());
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /user/me - parses the update request sent by the profile page, ignoring its id")
    void parsesProfileUpdateRequest() throws Exception {
        mockMvc.perform(
                put("/user/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "user-1",
                                  "username": "no1hardy",
                                  "email": "hardy@example.com",
                                  "passwordChange": {"password": "new-password", "currentPassword": "old-password"}
                                }
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<UserReq> captor = ArgumentCaptor.forClass(UserReq.class);
        verify(profileService).update(captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("no1hardy", forwarded.username());
        assertEquals("hardy@example.com", forwarded.email());
        assertEquals(new UserReq.PasswordChange("new-password", "old-password"), forwarded.passwordChange());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /user/{id} - parses the admin update request")
    void parsesAdminUpdateRequest() throws Exception {
        mockMvc.perform(
                put("/user/user-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "no1hardy", "firstname": "Hardy", "lastname": "Tester"}
                                """)
        )
                .andExpect(status().isOk());

        ArgumentCaptor<UserReq> captor = ArgumentCaptor.forClass(UserReq.class);
        verify(profileService).update(eq("user-1"), captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("no1hardy", forwarded.username());
        assertEquals("Hardy", forwarded.firstname());
        assertEquals("Tester", forwarded.lastname());
    }

    private static final UserRes HARDY = new UserRes(
            "user-1", "no1hardy", "hardy@example.com", "Hardy", "Tester", 12, 7, "/cdn/avatar.png", Role.ADMIN,
            LocalDateTime.of(2026, 6, 1, 12, 30, 15), LocalDateTime.of(2026, 5, 31, 8, 15, 45),
            UserApplicationStatus.ACCEPTED
    );

    private static final UserRes DELETED = new UserRes(
            "user-2", "deleted-user-2", null, null, null, 0, 0, null, Role.USER, null, null,
            UserApplicationStatus.PENDING
    );

    private static final String DELETED_JSON = """
            { "id": "user-2", "username": "deleted-user-2" }
            """;

    private static final String HARDY_JSON = """
            {
              "id": "user-1",
              "username": "no1hardy",
              "email": "hardy@example.com",
              "firstname": "Hardy",
              "lastname": "Tester",
              "points": 12,
              "lastReviewedPoints": 7,
              "avatarUrl": "/cdn/avatar.png",
              "role": "ADMIN",
              "applicationReviewedAt": "2026-06-01T12:30:15",
              "emailVerifiedAt": "2026-05-31T08:15:45",
              "userApplicationStatus": "ACCEPTED"
            }
            """;

    private static final String NO_USER_JSON = """
            {
              "id": null,
              "username": null,
              "email": null,
              "firstname": null,
              "lastname": null,
              "points": null,
              "lastReviewedPoints": null,
              "avatarUrl": null,
              "role": null,
              "applicationReviewedAt": null,
              "emailVerifiedAt": null,
              "userApplicationStatus": null
            }
            """;

    private static String data(String json) {
        return "{\"data\": " + json + "}";
    }

    private static MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder request) {
        return request.contentType(MediaType.APPLICATION_JSON).content("{\"username\": \"no1hardy\"}");
    }

    private static MockMultipartHttpServletRequestBuilder avatarUpload() {
        return multipart(HttpMethod.PUT, "/me/avatar").file(new MockMultipartFile("file", new byte[]{1}));
    }

    static Stream<Named<MockHttpServletRequestBuilder>> adminRequests() {
        return Stream.of(
                Named.of("GET /user", get("/user")),
                Named.of("GET /user/all", get("/user/all")),
                Named.of("GET /user/{id}", get("/user/user-1")),
                Named.of("PUT /user/{id}", withBody(put("/user/user-1"))),
                Named.of("DELETE /user/{id}", delete("/user/user-1"))
        );
    }

    @ParameterizedTest
    @MethodSource("adminRequests")
    @WithMockUser
    @DisplayName("admin endpoints - reject a user who is no admin")
    void rejectsNonAdmin(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isForbidden());

        verifyNoInteractions(profileService, signupService);
    }

    @ParameterizedTest
    @MethodSource("adminRequests")
    @DisplayName("admin endpoints - reject a request without a login, with 403 (#554)")
    void rejectsAnonymousOnAdminEndpoints(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isForbidden());

        verifyNoInteractions(profileService, signupService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user - answers with the active users")
    void answersList() throws Exception {
        when(profileService.list()).thenReturn(List.of(HARDY));
        when(profileService.listAll()).thenReturn(List.of(HARDY, DELETED));

        mockMvc.perform(get("/user"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("[" + HARDY_JSON + "]")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/all - answers with all users, deleted ones included")
    void answersListAll() throws Exception {
        when(profileService.list()).thenReturn(List.of(HARDY));
        when(profileService.listAll()).thenReturn(List.of(HARDY, DELETED));

        mockMvc.perform(get("/user/all"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("[" + HARDY_JSON + "," + DELETED_JSON + "]")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/{id} - answers with the user")
    void answersUser() throws Exception {
        when(profileService.get("user-1")).thenReturn(HARDY);

        mockMvc.perform(get("/user/user-1"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/{id} - answers with status 404 for an unknown user")
    void answersUnknownUser() throws Exception {
        when(profileService.get("unknown")).thenThrow(new UserNotFoundException("unknown"));

        mockMvc.perform(get("/user/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User ('unknown') not found."));
    }

    @Test
    @DisplayName("GET /user/check - answers without a login whether the username and email are available")
    void answersCheck() throws Exception {
        when(signupService.check("no1hardy", "hardy@example.com")).thenReturn(new CheckRes(false, true));

        mockMvc.perform(get("/user/check").param("username", "no1hardy").param("email", "hardy@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("{\"isUsernameAvailable\": false, \"isEmailAvailable\": true}")));
    }

    @Test
    @DisplayName("GET /user/check - takes neither parameter as required")
    void checksWithoutParameters() throws Exception {
        when(signupService.check(null, null)).thenReturn(new CheckRes(true, true));

        mockMvc.perform(get("/user/check"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("{\"isUsernameAvailable\": true, \"isEmailAvailable\": true}")));
    }

    @Test
    @DisplayName("GET /me - answers with the current user")
    void answersCurrentUser() throws Exception {
        when(profileService.getCurrentUser()).thenReturn(HARDY);

        mockMvc.perform(get("/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @DisplayName("GET /me - answers with empty fields for a user without data")
    void answersEmptyUser() throws Exception {
        when(profileService.getCurrentUser()).thenReturn(
                new UserRes(null, null, null, null, null, null, null, null, null, null, null, null)
        );

        mockMvc.perform(get("/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(NO_USER_JSON)));
    }

    @Test
    @DisplayName("POST /signup - answers with the new user, without a login")
    void answersSignup() throws Exception {
        when(signupService.create(any())).thenReturn(HARDY);

        mockMvc.perform(withBody(post("/signup")))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @DisplayName("POST /signup - answers with status 400 and both messages for an invalid user")
    void answersInvalidSignup() throws Exception {
        when(signupService.create(any())).thenThrow(new UserValidationException("email"));

        mockMvc.perform(withBody(post("/signup")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(
                        jsonPath("$.message").value(
                                "User validation failed for field: email. Please check the input and try again."
                        )
                )
                .andExpect(jsonPath("$.displayMessage").value("Das Feld 'email' ist ungültig."));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PUT /user/{id} - answers with the updated user")
    void answersAdminUpdate() throws Exception {
        when(profileService.update(eq("user-1"), any())).thenReturn(HARDY);

        mockMvc.perform(withBody(put("/user/user-1")))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /me/avatar - passes on the uploaded file and answers with the user")
    void answersAvatarUpload() throws Exception {
        when(profileService.updateAvatar(any())).thenReturn(HARDY);

        mockMvc.perform(avatarUpload())
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));

        ArgumentCaptor<MultipartFile> captor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(profileService).updateAvatar(captor.capture());
        assertArrayEquals(new byte[]{1}, captor.getValue().getBytes());
    }

    @Test
    @DisplayName("PUT /me/avatar - rejects an upload without a login, with 403 (#554)")
    void rejectsAnonymousAvatarUpload() throws Exception {
        mockMvc.perform(avatarUpload()).andExpect(status().isForbidden());

        verifyNoInteractions(profileService, signupService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /user/{id} - answers with the deleted user")
    void answersDelete() throws Exception {
        when(profileService.delete("user-1")).thenReturn(HARDY);

        mockMvc.perform(delete("/user/user-1"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }
}

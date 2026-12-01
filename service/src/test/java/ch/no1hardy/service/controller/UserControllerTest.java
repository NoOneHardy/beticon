package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.exception.user.UserNotFoundException;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.exception.user.UserValidationException;
import ch.no1hardy.service.front.user.CheckRes;
import ch.no1hardy.service.front.user.UserReq;
import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.model.user.Role;
import ch.no1hardy.service.model.user.UserApplicationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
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

public class UserControllerTest extends ApiTestBase {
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

        when(userService.update(any(UserReq.class))).thenReturn(res);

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
        Mockito.verify(userService, Mockito.times(1)).update(captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("No1HardyUpdated", forwarded.username());
        assertEquals("SilasUpdated", forwarded.firstname());
        assertEquals("HardyUpdated", forwarded.lastname());
        assertEquals("newsecurepassword", forwarded.password());
    }

    @Test
    @DisplayName("PUT /user/me - should reject the request when no user is authenticated")
    void shouldRejectWhenNotAuthenticated() throws Exception {
        UserReq dto = new UserReq("No1HardyUpdated", null, null, null, null, null, null);

        mockMvc.perform(
                put("/user/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
        )
                .andExpect(status().is4xxClientError());

        Mockito.verify(userService, Mockito.never()).update(any(UserReq.class));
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
        verify(userService).create(captor.capture());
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
        verify(userService).update(captor.capture());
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
        verify(userService).update(eq("user-1"), captor.capture());
        UserReq forwarded = captor.getValue();
        assertEquals("no1hardy", forwarded.username());
        assertEquals("Hardy", forwarded.firstname());
        assertEquals("Tester", forwarded.lastname());
    }

    @Test
    @DisplayName("POST /user/confirm - parses the email verification request")
    void parsesVerifyEmailRequest() throws Exception {
        mockMvc.perform(
                post("/user/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code": "verify-code"}
                                """)
        )
                .andExpect(status().isOk());

        verify(userService).verifyEmail(new VerifyEmailReq("verify-code"));
    }

    @Test
    @DisplayName("PUT /user/password-reset - parses the password reset request")
    void parsesResetPasswordRequest() throws Exception {
        mockMvc.perform(
                put("/user/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newPassword": "new-password", "code": "reset-code"}
                                """)
        )
                .andExpect(status().isOk());

        verify(userService).resetPassword(new ResetPasswordReq("reset-code", "new-password"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("PUT /user/resend-verification - answers whether the mail was sent")
    void answersWhetherVerificationMailWasSent(boolean sent) throws Exception {
        when(userService.sendEmailVerificationMail()).thenReturn(sent);

        mockMvc.perform(put("/user/resend-verification"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(sent));
    }

    @Test
    @DisplayName("PUT /user/resend-verification - answers with an error when nobody is logged in")
    void rejectsResendWithoutLogin() throws Exception {
        when(userService.sendEmailVerificationMail()).thenThrow(new NotLoggedInException());

        mockMvc.perform(put("/user/resend-verification"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("PUT /user/password-reset/request-link - answers whether the mail was sent")
    void answersWhetherPasswordResetMailWasSent(boolean sent) throws Exception {
        when(userService.sendPasswordResetMail("silas@test.ch")).thenReturn(sent);

        mockMvc.perform(put("/user/password-reset/request-link").param("email", "silas@test.ch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(sent));
    }

    @Test
    @DisplayName("PUT /user/password-reset/request-link - answers with an error for an unknown email")
    void rejectsPasswordResetLinkForUnknownEmail() throws Exception {
        when(userService.sendPasswordResetMail("silas@test.ch"))
                .thenThrow(new UserNotFoundException("silas@test.ch"));

        mockMvc.perform(put("/user/password-reset/request-link").param("email", "silas@test.ch"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User ('silas@test.ch') not found."));
    }

    @Test
    @DisplayName("PUT /user/password-reset/request-link - answers with an error without an email")
    void rejectsPasswordResetLinkWithoutEmail() throws Exception {
        mockMvc.perform(put("/user/password-reset/request-link"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("POST /user/confirm - answers with the user")
    void answersConfirmationWithUser() throws Exception {
        when(userService.verifyEmail(new VerifyEmailReq("verify-code"))).thenReturn(
                new UserRes(
                        "user-1", "no1hardy", "hardy@example.com", "Hardy", "Tester", 12, 7, "/cdn/avatar.png",
                        Role.USER, null, LocalDateTime.of(2026, 5, 31, 8, 15, 45), UserApplicationStatus.PENDING
                )
        );

        mockMvc.perform(confirmRequest())
                .andExpect(status().isOk())
                .andExpect(content().json("""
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
                            "applicationReviewedAt": null,
                            "emailVerifiedAt": "2026-05-31T08:15:45",
                            "userApplicationStatus": "PENDING"
                          }
                        }
                        """));
    }

    @Test
    @DisplayName("PUT /user/password-reset - answers with true")
    void answersPasswordResetWithTrue() throws Exception {
        when(userService.resetPassword(new ResetPasswordReq("reset-code", "new-password"))).thenReturn(true);

        mockMvc.perform(resetRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    @DisplayName("POST /user/confirm - answers with status 500 and both messages for an invalid code")
    void answersInvalidConfirmationCode() throws Exception {
        when(userService.verifyEmail(any(VerifyEmailReq.class))).thenThrow(
                new VerificationException("Invalid verification code", "Ungültiger Verifizierungscode")
        );

        mockMvc.perform(confirmRequest())
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Invalid verification code"))
                .andExpect(jsonPath("$.displayMessage").value("Ungültiger Verifizierungscode"));
    }

    @Test
    @DisplayName("PUT /user/password-reset - answers with status 500 and both messages for an invalid code")
    void answersInvalidPasswordResetCode() throws Exception {
        when(userService.resetPassword(any())).thenThrow(
                new VerificationException("Invalid password reset code", "Ungültiger Passwort-Zurücksetzungs-Code")
        );

        mockMvc.perform(resetRequest())
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Invalid password reset code"))
                .andExpect(jsonPath("$.displayMessage").value("Ungültiger Passwort-Zurücksetzungs-Code"));
    }

    private static final UserRes HARDY = new UserRes(
            "user-1", "no1hardy", "hardy@example.com", "Hardy", "Tester", 12, 7, "/cdn/avatar.png", Role.ADMIN,
            LocalDateTime.of(2026, 6, 1, 12, 30, 15), LocalDateTime.of(2026, 5, 31, 8, 15, 45),
            UserApplicationStatus.ACCEPTED
    );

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

        verifyNoInteractions(userService);
    }

    @ParameterizedTest
    @MethodSource("adminRequests")
    @DisplayName("admin endpoints - reject a request without a login")
    void rejectsAnonymousOnAdminEndpoints(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().is4xxClientError());

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user - answers with the active users")
    void answersList() throws Exception {
        when(userService.list()).thenReturn(List.of(HARDY));

        mockMvc.perform(get("/user"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("[" + HARDY_JSON + "]")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/all - answers with all users")
    void answersListAll() throws Exception {
        when(userService.listAll()).thenReturn(List.of(HARDY));

        mockMvc.perform(get("/user/all"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("[" + HARDY_JSON + "]")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/{id} - answers with the user")
    void answersUser() throws Exception {
        when(userService.get("user-1")).thenReturn(HARDY);

        mockMvc.perform(get("/user/user-1"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /user/{id} - answers with status 404 for an unknown user")
    void answersUnknownUser() throws Exception {
        when(userService.get("unknown")).thenThrow(new UserNotFoundException("unknown"));

        mockMvc.perform(get("/user/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User ('unknown') not found."));
    }

    @Test
    @DisplayName("GET /user/check - answers without a login whether the username and email are available")
    void answersCheck() throws Exception {
        when(userService.check("no1hardy", "hardy@example.com")).thenReturn(new CheckRes(false, true));

        mockMvc.perform(get("/user/check").param("username", "no1hardy").param("email", "hardy@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("{\"isUsernameAvailable\": false, \"isEmailAvailable\": true}")));
    }

    @Test
    @DisplayName("GET /user/check - takes neither parameter as required")
    void checksWithoutParameters() throws Exception {
        when(userService.check(null, null)).thenReturn(new CheckRes(true, true));

        mockMvc.perform(get("/user/check"))
                .andExpect(status().isOk())
                .andExpect(content().json(data("{\"isUsernameAvailable\": true, \"isEmailAvailable\": true}")));
    }

    @Test
    @DisplayName("GET /me - answers with the current user")
    void answersCurrentUser() throws Exception {
        when(userService.getCurrentUser()).thenReturn(HARDY);

        mockMvc.perform(get("/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @DisplayName("GET /me - answers with empty fields for a user without data")
    void answersEmptyUser() throws Exception {
        when(userService.getCurrentUser()).thenReturn(
                new UserRes(null, null, null, null, null, null, null, null, null, null, null, null)
        );

        mockMvc.perform(get("/me"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(NO_USER_JSON)));
    }

    @Test
    @DisplayName("POST /signup - answers with the new user, without a login")
    void answersSignup() throws Exception {
        when(userService.create(any())).thenReturn(HARDY);

        mockMvc.perform(withBody(post("/signup")))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @DisplayName("POST /signup - answers with status 400 and both messages for an invalid user")
    void answersInvalidSignup() throws Exception {
        when(userService.create(any())).thenThrow(new UserValidationException("email"));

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
        when(userService.update(eq("user-1"), any())).thenReturn(HARDY);

        mockMvc.perform(withBody(put("/user/user-1")))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    @Test
    @WithMockUser
    @DisplayName("PUT /me/avatar - passes on the uploaded file and answers with the user")
    void answersAvatarUpload() throws Exception {
        when(userService.updateAvatar(any())).thenReturn(HARDY);

        mockMvc.perform(avatarUpload())
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));

        ArgumentCaptor<MultipartFile> captor = ArgumentCaptor.forClass(MultipartFile.class);
        verify(userService).updateAvatar(captor.capture());
        assertArrayEquals(new byte[]{1}, captor.getValue().getBytes());
    }

    @Test
    @DisplayName("PUT /me/avatar - rejects an upload without a login")
    void rejectsAnonymousAvatarUpload() throws Exception {
        mockMvc.perform(avatarUpload()).andExpect(status().is4xxClientError());

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE /user/{id} - answers with the deleted user")
    void answersDelete() throws Exception {
        when(userService.delete("user-1")).thenReturn(HARDY);

        mockMvc.perform(delete("/user/user-1"))
                .andExpect(status().isOk())
                .andExpect(content().json(data(HARDY_JSON)));
    }

    private static MockHttpServletRequestBuilder confirmRequest() {
        return post("/user/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"code": "verify-code"}
                        """);
    }

    private static MockHttpServletRequestBuilder resetRequest() {
        return put("/user/password-reset")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"newPassword": "new-password", "code": "reset-code"}
                        """);
    }
}

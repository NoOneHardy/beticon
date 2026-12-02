package ch.no1hardy.service.controller;

import ch.no1hardy.service.user.web.UserRes;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.user.domain.Role;
import ch.no1hardy.service.user.domain.UserApplicationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VerificationControllerTest extends ApiTestBase {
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

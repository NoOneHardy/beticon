package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.user.UserModuleTestBase;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.web.VerifyEmailReq;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EmailVerificationServiceTest extends UserModuleTestBase {
    @Autowired
    private EmailVerificationService service;

    @Test
    @DisplayName("confirm(VerifyEmailReq) - should verify the email of the code's user, use up the code and answer with the user")
    void confirmsEmail() {
        when(verificationService.check("email-code", VerificationCodeType.EMAIL)).thenReturn(Optional.of("me-me"));
        Map<String, Object> other = user("other");

        UserRes res = service.confirm(new VerifyEmailReq("email-code"));

        assertThat(res.id()).isEqualTo("me-me");
        assertThat(res.emailVerifiedAt()).isCloseTo(LocalDateTime.now(), within(Duration.ofSeconds(30)));
        assertThat(((Timestamp) user("me-me").get("email_verified_at")).toLocalDateTime())
                .isCloseTo(LocalDateTime.now(), within(Duration.ofSeconds(30)));
        assertThat(user("other")).isEqualTo(other);
        verify(verificationService).delete("email-code");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "missing"})
    @DisplayName("confirm(VerifyEmailReq) - should reject a code without a stored user and change nothing")
    void rejectsCodeWithoutUser(String userId) {
        when(verificationService.check("email-code", VerificationCodeType.EMAIL))
                .thenReturn(userId.isEmpty() ? Optional.empty() : Optional.of(userId));
        Map<String, Object> before = user("me-me");

        assertThatExceptionOfType(VerificationException.class)
                .isThrownBy(() -> service.confirm(new VerifyEmailReq("email-code")))
                .withMessage("Invalid verification code");

        assertThat(user("me-me")).isEqualTo(before);
        verify(verificationService, never()).delete(any());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("resendToLoggedInUser() - should mail the logged-in user an email code valid for the configured minutes, and answer whether it was sent")
    void resendsCode(boolean sent) {
        when(verificationService.issue("me-me", VerificationCodeType.EMAIL, 5)).thenReturn("email-code");
        when(
                mailService.sendMail(
                        eq("me-me@example.com"), eq("Bestätige deine Emailadresse"),
                        contains("/verify-email?code=email-code")
                )
        ).thenReturn(sent);

        assertThat(service.resendToLoggedInUser()).isEqualTo(sent);
    }

    @Test
    @DisplayName("resendToLoggedInUser() - should issue and mail nothing when the email is already verified")
    void resendsNothingForVerifiedEmail() {
        set("me-me", "email_verified_at = now()");

        assertThat(service.resendToLoggedInUser()).isFalse();

        verifyNoInteractions(verificationService, mailService);
    }

    @Test
    @DisplayName("resendToLoggedInUser() - should reject the request when nobody is logged in")
    void rejectsResendWithoutLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertThatExceptionOfType(NotLoggedInException.class).isThrownBy(service::resendToLoggedInUser);

        verifyNoInteractions(verificationService, mailService);
    }

    @Test
    @DisplayName("sendTo(String) - should mail the given user an email code")
    void sendsCode() {
        when(verificationService.issue("other", VerificationCodeType.EMAIL, 5)).thenReturn("email-code");
        when(mailService.sendMail(eq("other@example.com"), anyString(), contains("code=email-code")))
                .thenReturn(true);

        assertThat(service.sendTo("other")).isTrue();
    }

    @Test
    @DisplayName("sendTo(String) - should reject an unknown user")
    void rejectsUnknownUser() {
        assertThatExceptionOfType(UserNotFoundException.class).isThrownBy(() -> service.sendTo("missing"))
                .withMessage("User ('missing') not found.");

        verifyNoInteractions(verificationService, mailService);
    }
}

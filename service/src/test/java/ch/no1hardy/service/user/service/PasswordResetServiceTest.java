package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.UserModuleTestBase;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.ResetPasswordReq;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest extends UserModuleTestBase {
    @Autowired
    private PasswordResetService service;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("sendLink(String) - should mail the user of the email a reset code valid for the configured minutes, and answer whether it was sent")
    void sendsLink(boolean sent) {
        when(verificationService.issue("other", VerificationCodeType.PASSWORD_RESET, 10)).thenReturn("reset-code");
        when(
                mailService.sendMail(
                        eq("other@example.com"), eq("Password zurücksetzen"),
                        contains("/password-reset?code=reset-code")
                )
        ).thenReturn(sent);

        assertThat(service.sendLink("other@example.com")).isEqualTo(sent);
    }

    @Test
    @DisplayName("sendLink(String) - should reject an unknown email")
    void rejectsUnknownEmail() {
        assertThatExceptionOfType(UserNotFoundException.class)
                .isThrownBy(() -> service.sendLink("missing@example.com"))
                .withMessage("User ('missing@example.com') not found.");

        verifyNoInteractions(verificationService, mailService);
    }

    @Test
    @DisplayName("reset(ResetPasswordReq) - should store the hash of the new password for the code's user and use up the code")
    void resetsPassword() {
        when(verificationService.check("reset-code", VerificationCodeType.PASSWORD_RESET))
                .thenReturn(Optional.of("me-me"));
        Map<String, Object> other = user("other");

        assertThat(service.reset(new ResetPasswordReq("reset-code", "new-password"))).isTrue();

        assertThat(passwordEncoder.matches("new-password", (String) user("me-me").get("password"))).isTrue();
        assertThat(user("other")).isEqualTo(other);
        verify(verificationService).delete("reset-code");
    }

    @Test
    @DisplayName("reset(ResetPasswordReq) - should store a new password however short it is (#515)")
    void resetsToShortPassword() {
        when(verificationService.check("reset-code", VerificationCodeType.PASSWORD_RESET))
                .thenReturn(Optional.of("me-me"));

        service.reset(new ResetPasswordReq("reset-code", "pw"));

        assertThat(passwordEncoder.matches("pw", (String) user("me-me").get("password"))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "missing"})
    @DisplayName("reset(ResetPasswordReq) - should reject a code without a stored user and change nothing")
    void rejectsCodeWithoutUser(String userId) {
        when(verificationService.check("reset-code", VerificationCodeType.PASSWORD_RESET))
                .thenReturn(userId.isEmpty() ? Optional.empty() : Optional.of(userId));
        Map<String, Object> before = user("me-me");

        assertThatExceptionOfType(VerificationException.class)
                .isThrownBy(() -> service.reset(new ResetPasswordReq("reset-code", "new-password")))
                .withMessage("Invalid password reset code");

        assertThat(user("me-me")).isEqualTo(before);
        verify(verificationService, never()).delete(any());
    }
}

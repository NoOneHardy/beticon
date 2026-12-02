package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.UserModuleTestBase;

import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.web.CheckRes;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.verification.VerificationCodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

class SignupServiceTest extends UserModuleTestBase {
    @Autowired
    private SignupService signupService;

    private static UserReq signup(String username, String email) {
        return new UserReq(username, "secret-password", email, "New", "Comer", "/ignored.png", null);
    }

    @Test
    @DisplayName("create(UserReq) - should store the user with a hashed password and as a pending player")
    void storesSignup() {
        UserRes created = signupService.create(signup("newcomer", "new@example.com"));

        assertThat(user(created.id()))
                .containsEntry("username", "newcomer")
                .containsEntry("email", "new@example.com")
                .containsEntry("firstname", "New")
                .containsEntry("lastname", "Comer")
                .containsEntry("avatar_url", null)
                .containsEntry("email_verified_at", null)
                .containsEntry("application_reviewed_at", null);
        assertThat(((Number) user(created.id()).get("role")).intValue()).isZero();
        assertThat(((Number) user(created.id()).get("user_application_status")).intValue()).isZero();
        assertThat(passwordEncoder.matches("secret-password", (String) user(created.id()).get("password"))).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "other, other@example.com, Email other@example.com is already taken",
            "other, new@example.com, Username other is already taken",
            "abc, other@example.com, Email other@example.com is already taken",
            "abc, no-email, username must be at least 5 characters long",
            "newcomer, no-email, Invalid email format",
            "newcomer, , User validation failed for field: email. Please check the input and try again."
    })
    @DisplayName("create(UserReq) - should reject taken values before invalid ones, and store nothing")
    void rejectsSignup(String username, String email, String message) {
        assertThatExceptionOfType(UserValidationException.class)
                .isThrownBy(() -> signupService.create(signup(username, email)))
                .withMessage(message);

        assertThat(countUsers()).isEqualTo(2);
        verifyNoInteractions(verificationService, mailService);
    }

    @Test
    @DisplayName("create(UserReq) - should reject a missing field before an invalid one")
    void rejectsMissingBeforeInvalid() {
        UserReq dto = new UserReq("abc", "secret-password", "new@example.com", "New", null, null, null);

        assertThatThrownBy(() -> signupService.create(dto)).isInstanceOf(UserValidationException.class)
                .hasMessageContaining("field: lastname");
    }

    @ParameterizedTest
    @CsvSource({
            "new1, new@example.com, pw, a, b, username",
            "newcomer, no-email, pw, a, b, firstname",
            "newcomer, no-email, pw, New, b, lastname",
            "newcomer, @, pw, New, Comer, email",
            "newcomer, new@example.com, pw, New, Comer, password"
    })
    @DisplayName("create(UserReq) - should report the first invalid field")
    void reportsFirstInvalidField(
            String username, String email, String password, String firstname, String lastname, String field
    ) {
        UserReq dto = new UserReq(username, password, email, firstname, lastname, null, null);

        assertThatThrownBy(() -> signupService.create(dto)).isInstanceOf(UserValidationException.class)
                .hasMessageStartingWith(field + " must be at least ");
    }

    @Test
    @DisplayName("create(UserReq) - should accept the username and email of a deleted user")
    void reusesValuesOfDeletedUser() {
        set("other", "deleted_at = now()");
        signupService.create(signup("other", "other@example.com"));

        assertThat(countUsers()).isEqualTo(3);
    }

    @Test
    @DisplayName("check(String, String) - should tell which values an active user has")
    void checksAvailability() {
        assertThat(signupService.check("other", "other@example.com")).isEqualTo(new CheckRes(false, false));
        assertThat(signupService.check("other", null)).isEqualTo(new CheckRes(false, true));
        assertThat(signupService.check(null, "other@example.com")).isEqualTo(new CheckRes(true, false));
        assertThat(signupService.check("newcomer", "new@example.com")).isEqualTo(new CheckRes(true, true));

        set("other", "deleted_at = now()");
        assertThat(signupService.check("other", "other@example.com")).isEqualTo(new CheckRes(true, true));
    }

    @Test
    @DisplayName("create(UserReq) - should mail the new user a code that confirms the email")
    void sendsVerificationMail() {
        when(verificationService.issue(anyString(), eq(VerificationCodeType.EMAIL), eq(5))).thenReturn("email-code");

        UserRes created = signupService.create(signup("newcomer", "new@example.com"));

        verify(verificationService).issue(created.id(), VerificationCodeType.EMAIL, 5);
        verify(mailService)
                .sendMail(eq("new@example.com"), eq("Bestätige deine Emailadresse"), contains("code=email-code"));
    }

    @ParameterizedTest
    @CsvSource(value = {
            "NULL, NULL, NULL, NULL, NULL, username",
            "newcomer, NULL, '', NULL, NULL, email",
            "newcomer, '', new@example.com, NULL, NULL, password",
            "newcomer, NULL, new@example.com, NULL, NULL, password",
            "newcomer, secret-password, '', NULL, NULL, email",
            "newcomer, secret-password, new@example.com, '', NULL, firstname",
            "newcomer, secret-password, new@example.com, New, '', lastname",
            "'', secret-password, new@example.com, New, Comer, username"
    }, nullValues = "NULL")
    @DisplayName("create(UserReq) - should report the first missing or empty field")
    void reportsFirstMissingField(
            String username, String password, String email, String firstname, String lastname, String field
    ) {
        UserReq dto = new UserReq(username, password, email, firstname, lastname, null, null);

        assertThatThrownBy(() -> signupService.create(dto)).isInstanceOf(UserValidationException.class)
                .hasMessageContaining("failed for field: " + field + ".");
        assertThat(countUsers()).isEqualTo(2);
    }
}

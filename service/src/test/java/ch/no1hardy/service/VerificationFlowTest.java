package ch.no1hardy.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.user.service.SignupService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.service.EmailVerificationService;
import ch.no1hardy.service.user.service.PasswordResetService;
import ch.no1hardy.service.user.service.VerificationMailService;
import ch.no1hardy.service.user.web.ResetPasswordReq;
import ch.no1hardy.service.user.web.VerifyEmailReq;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

@SpringBootTest
class VerificationFlowTest {
    private static final int EMAIL = 0;
    private static final int PASSWORD_RESET = 1;

    @Autowired
    private EmailVerificationService emailVerificationService;
    @Autowired
    private PasswordResetService passwordResetService;
    @Autowired
    private SignupService signupService;
    @Autowired
    private LoginHooks loginHooks;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private VerificationMailService verificationMailService;

    @BeforeEach
    void insertUsers() {
        insertUser("me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me");
        when(verificationMailService.sendEmailVerificationMail(any(), any())).thenReturn(true);
        when(verificationMailService.sendPasswordResetMail(any(), any())).thenReturn(true);
    }

    @AfterEach
    void deleteEverything() {
        jdbcTemplate.update("delete from verification_code");
        jdbcTemplate.update("delete from `beticon-user`");
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), timestamp '2020-01-01 00:00:00', ?, 'A', 'B', 'old-hash'," +
                        " ?, 0)",
                id, id + "@example.com", id
        );
    }

    private void insertCode(String code, String user, Integer type, int expiresInMinutes, int createdMinutesAgo) {
        LocalDateTime now = LocalDateTime.now();
        insertCode(code, user, type, now.plusMinutes(expiresInMinutes), now.minusMinutes(createdMinutesAgo));
    }

    private void insertCode(
            String code, String user, Integer type, LocalDateTime expiresAt, LocalDateTime createdAt
    ) {
        jdbcTemplate.update(
                "insert into verification_code (id, created_at, updated_at, code, expires_at, type, user_id)" +
                        " values (?, ?, ?, ?, ?, ?, ?)",
                "id-" + code, createdAt, createdAt, code, expiresAt, type, user
        );
    }

    private boolean isStored(String code) {
        return jdbcTemplate
                .queryForObject("select count(*) from verification_code where code = ?", Integer.class, code) == 1;
    }

    private Map<String, Object> user(String id) {
        return jdbcTemplate.queryForMap("select * from `beticon-user` where id = ?", id);
    }

    private String mailedCode() {
        return mockingDetails(verificationMailService).getInvocations().stream()
                .map(invocation -> invocation.getArgument(1, String.class))
                .reduce((first, last) -> last)
                .orElseThrow();
    }

    private <T> T inRequest(Supplier<T> call) {
        try (EntityManager session = entityManagerFactory.createEntityManager()) {
            TransactionSynchronizationManager.bindResource(entityManagerFactory, new EntityManagerHolder(session));
            return call.get();
        } finally {
            TransactionSynchronizationManager.unbindResource(entityManagerFactory);
        }
    }

    private boolean resend() {
        return inRequest(() -> emailVerificationService.resendToLoggedInUser());
    }

    private boolean requestReset() {
        return inRequest(() -> passwordResetService.sendLink("me@example.com"));
    }

    private UserRes confirm(String code) {
        return inRequest(() -> emailVerificationService.confirm(new VerifyEmailReq(code)));
    }

    private boolean reset(String code) {
        return inRequest(() -> passwordResetService.reset(new ResetPasswordReq(code, "new-password")));
    }

    private void assertInvalidVerificationCode(Runnable flow) {
        assertRejected(flow, "Invalid verification code", "Ungültiger Verifizierungscode");
    }

    private void assertInvalidResetCode(Runnable flow) {
        assertRejected(flow, "Invalid password reset code", "Ungültiger Passwort-Zurücksetzungs-Code");
    }

    private void assertRejected(Runnable flow, String message, String displayMessage) {
        Map<String, Object> before = user("me");

        assertThatExceptionOfType(VerificationException.class).isThrownBy(flow::run).satisfies(e -> {
            assertThat(e.getMessage()).isEqualTo(message);
            assertThat(e.getDisplayMessage()).isEqualTo(displayMessage);
        });

        assertThat(user("me")).isEqualTo(before);
    }

    @Test
    @DisplayName("create(UserReq) - should mail a code that confirms the email of the new user")
    void confirmsEmailAfterSignup() {
        UserRes created = inRequest(
                () -> signupService.create(
                        new UserReq("newcomer", "secret-password", "new@example.com", "New", "Comer", null, null)
                )
        );
        assertThat(created.emailVerifiedAt()).isNull();

        UserRes confirmed = confirm(mailedCode());

        assertThat(confirmed.id()).isEqualTo(created.id());
        assertThat(confirmed.emailVerifiedAt()).isCloseTo(LocalDateTime.now(), within(Duration.ofSeconds(30)));
        assertThat(user(created.id()).get("email_verified_at")).isNotNull();
        assertThat(user("me").get("email_verified_at")).isNull();
    }

    @Test
    @DisplayName("resendToLoggedInUser() - should mail the logged-in user a code that confirms the email")
    void confirmsEmailAfterResend() {
        assertThat(resend()).isTrue();

        assertThat(confirm(mailedCode()).id()).isEqualTo("me");
        assertThat(user("me").get("email_verified_at")).isNotNull();
    }

    @Test
    @DisplayName("sendLink(String) - should mail a code that resets the password")
    void resetsPassword() {
        assertThat(requestReset()).isTrue();

        assertThat(reset(mailedCode())).isTrue();

        assertThat(passwordEncoder.matches("new-password", (String) user("me").get("password"))).isTrue();
        assertThat(user("other").get("password")).isEqualTo("old-hash");
    }

    @Test
    @DisplayName("resendToLoggedInUser() - should issue an email code valid for the configured minutes")
    void storesEmailCode() {
        resend();

        assertStored(mailedCode(), EMAIL, 5);
    }

    @Test
    @DisplayName("sendLink(String) - should issue a reset code valid for the configured minutes")
    void storesPasswordResetCode() {
        requestReset();

        assertStored(mailedCode(), PASSWORD_RESET, 10);
    }

    private void assertStored(String code, int type, int validMinutes) {
        Map<String, Object> row = jdbcTemplate
                .queryForMap(
                        "select type, user_id, expires_at, deleted_at from verification_code where code = ?", code
                );
        assertThat(((Number) row.get("type")).intValue()).isEqualTo(type);
        assertThat(row.get("user_id")).isEqualTo("me");
        assertThat(row.get("deleted_at")).isNull();
        assertThat(((Timestamp) row.get("expires_at")).toLocalDateTime())
                .isCloseTo(LocalDateTime.now().plusMinutes(validMinutes), within(Duration.ofSeconds(30)));
    }

    @Test
    @DisplayName("issuing a code - should leave the user as it is")
    void leavesUserAlone() {
        Map<String, Object> before = user("me");

        resend();
        requestReset();

        assertThat(user("me")).isEqualTo(before);
    }

    @Test
    @DisplayName("issuing a code - should store none and answer false when the mail can't be sent")
    void storesNoCodeWhenMailFails() {
        when(verificationMailService.sendEmailVerificationMail(any(), any())).thenReturn(false);
        when(verificationMailService.sendPasswordResetMail(any(), any())).thenReturn(false);

        assertThat(resend()).isFalse();
        assertThat(isStored(mailedCode())).isFalse();
        assertThat(requestReset()).isFalse();
        assertThat(isStored(mailedCode())).isFalse();
        inRequest(
                () -> signupService.create(
                        new UserReq("newcomer", "secret-password", "new@example.com", "New", "Comer", null, null)
                )
        );
        assertThat(isStored(mailedCode())).isFalse();
        assertThat(jdbcTemplate.queryForObject("select count(*) from `beticon-user`", Integer.class)).isEqualTo(3);
    }

    @Test
    @DisplayName("issuing a code - should store none when building the mail fails")
    void storesNoCodeWhenMailThrows() {
        when(verificationMailService.sendEmailVerificationMail(any(), any()))
                .thenThrow(new IllegalStateException("no mail"));
        when(verificationMailService.sendPasswordResetMail(any(), any()))
                .thenThrow(new IllegalStateException("no mail"));

        assertThatThrownBy(this::resend).hasMessage("no mail");
        assertThat(isStored(mailedCode())).isFalse();
        assertThatThrownBy(this::requestReset).hasMessage("no mail");
        assertThat(isStored(mailedCode())).isFalse();
    }

    @Test
    @DisplayName("create(UserReq) - should keep the new user but store no code when building the mail fails")
    void keepsSignupWithoutCodeWhenMailThrows() {
        when(verificationMailService.sendEmailVerificationMail(any(), any()))
                .thenThrow(new IllegalStateException("no mail"));

        assertThatThrownBy(
                () -> inRequest(
                        () -> signupService.create(
                                new UserReq(
                                        "newcomer", "secret-password", "new@example.com", "New", "Comer", null, null
                                )
                        )
                )
        ).hasMessage("no mail");

        assertThat(isStored(mailedCode())).isFalse();
        assertThat(jdbcTemplate.queryForList("select username from `beticon-user`", String.class))
                .containsExactlyInAnyOrder("me", "other", "newcomer");
    }

    @Test
    @DisplayName("issuing a code - should keep the older code valid when the mail of the newer one can't be sent")
    void keepsOlderCodeWhenMailFails() {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);
        when(verificationMailService.sendEmailVerificationMail(any(), any())).thenReturn(false);
        when(verificationMailService.sendPasswordResetMail(any(), any())).thenReturn(false);

        resend();
        requestReset();

        assertThat(confirm("email").id()).isEqualTo("me");
        assertThat(reset("reset")).isTrue();
    }

    @Test
    @DisplayName("resendToLoggedInUser() - should issue no code when the email is already verified")
    void issuesNothingForVerifiedEmail() {
        jdbcTemplate.update("update `beticon-user` set email_verified_at = now() where id = 'me'");

        assertThat(resend()).isFalse();

        assertThat(jdbcTemplate.queryForObject("select count(*) from verification_code", Integer.class)).isZero();
        assertThat(mockingDetails(verificationMailService).getInvocations()).isEmpty();
    }

    @Test
    @DisplayName("codes - should be rejected when the user has a newer one")
    void rejectsOlderCode() {
        insertCode("old-email", "me", EMAIL, 10, 2);
        insertCode("new-email", "me", EMAIL, 5, 1);
        insertCode("old-reset", "me", PASSWORD_RESET, 10, 2);
        insertCode("new-reset", "me", PASSWORD_RESET, 5, 1);

        assertInvalidVerificationCode(() -> confirm("old-email"));
        assertInvalidVerificationCode(() -> reset("old-reset"));

        assertThat(confirm("new-email").id()).isEqualTo("me");
        assertThat(reset("new-reset")).isTrue();
    }

    @Test
    @DisplayName("codes - should be accepted by their age, not by the order of their ids")
    void acceptsNewestCodeInAnyOrder() {
        insertCode("a-new", "me", EMAIL, 5, 1);
        insertCode("b-old", "me", EMAIL, 10, 2);

        assertInvalidVerificationCode(() -> confirm("b-old"));
        assertThat(confirm("a-new").id()).isEqualTo("me");
    }

    @Test
    @DisplayName("codes - should accept the first stored one when two were issued at the same time")
    void acceptsFirstOfTie() {
        LocalDateTime now = LocalDateTime.now();
        insertCode("a-first", "me", EMAIL, now.plusMinutes(5), now);
        insertCode("b-second", "me", EMAIL, now.plusMinutes(5), now);

        assertInvalidVerificationCode(() -> confirm("b-second"));
        assertThat(confirm("a-first").id()).isEqualTo("me");
    }

    @Test
    @DisplayName("codes - should ignore newer ones of another type, of another user or expired ones")
    void ignoresOtherNewerCodes() {
        insertCode("email", "me", EMAIL, 10, 5);
        insertCode("reset", "me", PASSWORD_RESET, 10, 4);
        insertCode("no-type", "me", null, 10, 1);
        insertCode("other-email", "other", EMAIL, 10, 1);
        insertCode("other-reset", "other", PASSWORD_RESET, 10, 1);
        insertCode("expired-email", "me", EMAIL, -1, 1);
        insertCode("expired-reset", "me", PASSWORD_RESET, -1, 1);

        assertThat(confirm("email").id()).isEqualTo("me");
        assertThat(reset("reset")).isTrue();
    }

    @Test
    @DisplayName("codes - should count soft-deleted ones like the others")
    void countsDeletedCodes() {
        insertCode("old", "me", EMAIL, 10, 2);
        insertCode("new", "me", EMAIL, 10, 1);
        jdbcTemplate.update("update verification_code set deleted_at = now() where code = 'new'");

        assertInvalidVerificationCode(() -> confirm("old"));
        assertThat(confirm("new").id()).isEqualTo("me");
    }

    @Test
    @DisplayName("codes - should be rejected for the other type and stay usable for their own")
    void rejectsWrongType() {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);

        assertInvalidVerificationCode(() -> confirm("reset"));
        assertInvalidVerificationCode(() -> reset("email"));

        assertThat(confirm("email").id()).isEqualTo("me");
        assertThat(reset("reset")).isTrue();
    }

    @Test
    @DisplayName("codes - should be rejected when they have no type")
    void rejectsMissingType() {
        insertCode("no-type", "me", null, 10, 1);

        assertInvalidVerificationCode(() -> confirm("no-type"));
        assertInvalidVerificationCode(() -> reset("no-type"));
    }

    @Test
    @DisplayName("codes - should be rejected when they are expired, and stay stored")
    void rejectsExpired() {
        insertCode("email", "me", EMAIL, -1, 5);
        insertCode("reset", "me", PASSWORD_RESET, -1, 5);

        assertInvalidVerificationCode(() -> confirm("email"));
        assertInvalidVerificationCode(() -> reset("reset"));

        assertThat(isStored("email")).isTrue();
        assertThat(isStored("reset")).isTrue();
    }

    static Stream<Arguments> unknownCodes() {
        return Stream.of(Arguments.of("unknown"), Arguments.of(""), Arguments.of((String) null));
    }

    @ParameterizedTest
    @MethodSource("unknownCodes")
    @DisplayName("codes - should be rejected with the message of the flow when they are unknown")
    void rejectsUnknown(String code) {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);

        assertInvalidVerificationCode(() -> confirm(code));
        assertInvalidResetCode(() -> reset(code));
    }

    @Test
    @DisplayName("codes - should be rejected like unknown ones when they belong to no user")
    void rejectsCodeWithoutUser() {
        insertCode("email", null, EMAIL, 10, 1);
        insertCode("reset", null, PASSWORD_RESET, 10, 1);

        assertInvalidVerificationCode(() -> confirm("email"));
        assertInvalidResetCode(() -> reset("reset"));
        assertInvalidResetCode(() -> reset("email"));
    }

    @Test
    @DisplayName("codes - should be deleted by their use and not work twice")
    void worksOnce() {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);

        confirm("email");
        reset("reset");

        assertThat(isStored("email")).isFalse();
        assertThat(isStored("reset")).isFalse();
        assertInvalidVerificationCode(() -> confirm("email"));
        assertInvalidResetCode(() -> reset("reset"));
    }

    @Test
    @DisplayName("codes - should make the previous one the most recent again once the newer one is used")
    void fallsBackToPreviousCode() {
        insertCode("old", "me", EMAIL, 10, 2);
        insertCode("new", "me", EMAIL, 10, 1);

        confirm("new");

        assertThat(confirm("old").id()).isEqualTo("me");
    }

    @Test
    @DisplayName("codes - should work for a deleted user")
    void worksForDeletedUser() {
        jdbcTemplate.update("update `beticon-user` set deleted_at = now() where id = 'me'");
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);

        assertThat(confirm("email").id()).isEqualTo("me");
        assertThat(reset("reset")).isTrue();
        assertThat(user("me").get("deleted_at")).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {EMAIL, PASSWORD_RESET})
    @DisplayName("codes - should break the flow and the login when their expiry is missing")
    void failsWithoutExpiry(int type) {
        insertCode("no-expiry", "me", type, null, LocalDateTime.now());

        assertThatThrownBy(() -> {
            if (type == EMAIL) confirm("no-expiry");
            else reset("no-expiry");
        }).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(this::login).isInstanceOf(NullPointerException.class);
        assertThat(isStored("no-expiry")).isTrue();
    }

    private void login() {
        inRequest(() -> {
            loginHooks.beforeLogin();
            return null;
        });
    }

    @Test
    @DisplayName("beforeLogin() - should delete the expired codes of everyone and keep the valid ones")
    void clearsExpiredCodes() {
        insertCode("mine", "me", EMAIL, -1, 5);
        insertCode("others", "other", PASSWORD_RESET, -1, 5);
        insertCode("nobodys", null, EMAIL, -1, 5);
        insertCode("valid", "me", EMAIL, 10, 5);

        login();

        assertThat(List.of("mine", "others", "nobodys", "valid")).filteredOn(this::isStored).containsExactly("valid");
    }

    @Test
    @DisplayName("codes - should be rejected like unknown ones when their user doesn't exist")
    void rejectsCodeOfMissingUser() {
        jdbcTemplate.execute("set referential_integrity false");
        try {
            insertCode("email", "missing", EMAIL, 10, 1);
            insertCode("reset", "missing", PASSWORD_RESET, 10, 1);

            assertInvalidVerificationCode(() -> confirm("email"));
            assertInvalidResetCode(() -> reset("reset"));
            assertThat(isStored("email")).isTrue();
            assertThat(isStored("reset")).isTrue();
        } finally {
            jdbcTemplate.update("delete from verification_code");
            jdbcTemplate.execute("set referential_integrity true");
        }
    }
}

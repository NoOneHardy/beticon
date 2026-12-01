package ch.no1hardy.service.verification;

import ch.no1hardy.service.verification.persistence.VerificationCodeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

import static ch.no1hardy.service.verification.VerificationCodeType.EMAIL;
import static ch.no1hardy.service.verification.VerificationCodeType.PASSWORD_RESET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;

class VerificationServiceTest extends VerificationModuleTestBase {
    @Autowired
    private VerificationService service;

    @MockitoSpyBean
    private VerificationCodeRepository repository;

    private void assertRejected(String code, VerificationCodeType type) {
        assertThatExceptionOfType(VerificationException.class).isThrownBy(() -> service.check(code, type))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("Invalid verification code");
                    assertThat(e.getDisplayMessage()).isEqualTo("Ungültiger Verifizierungscode");
                });
    }

    @Test
    @DisplayName("issue() - should store a code of the user and the type")
    void storesIssuedCode() {
        String code = service.issue("me", PASSWORD_RESET, 15);

        assertThat(storedCodes()).containsExactly(code);
        Map<String, Object> row = jdbcTemplate.queryForMap("select * from verification_code");
        assertThat(row.get("user_id")).isEqualTo("me");
        assertThat(((Number) row.get("type")).intValue()).isEqualTo(1);
        assertThat(((Timestamp) row.get("expires_at")).toLocalDateTime())
                .isCloseTo(LocalDateTime.now().plusMinutes(15), within(Duration.ofSeconds(30)));
    }

    @Test
    @DisplayName("issue() - should leave the user as it is")
    void leavesUserAlone() {
        Map<String, Object> before = jdbcTemplate.queryForMap("select * from `beticon-user` where id = 'me'");

        service.issue("me", EMAIL, 10);

        assertThat(jdbcTemplate.queryForMap("select * from `beticon-user` where id = 'me'")).isEqualTo(before);
        assertThat(storedCodes()).hasSize(1);
    }

    @Test
    @DisplayName("check() - should return the user of an issued code")
    void acceptsIssuedCode() {
        String code = service.issue("me", EMAIL, 10);

        assertThat(service.check(code, EMAIL)).contains("me");
    }

    @Test
    @DisplayName("check() - should return empty for an unknown code and leave the valid ones")
    void findsNoUnknownCode() {
        insertCode("email", "me", EMAIL, 10, 1);

        assertThat(service.check("unknown", EMAIL)).isEmpty();
        assertThat(service.check(null, EMAIL)).isEmpty();
        assertThat(service.check("email", EMAIL)).contains("me");
    }

    @Test
    @DisplayName("check() - should return empty for a code without a user")
    void findsNoUserOfOrphanedCode() {
        insertCode("orphaned", null, EMAIL, 10, 1);

        assertThat(service.check("orphaned", EMAIL)).isEmpty();
        assertThat(service.check("orphaned", PASSWORD_RESET)).isEmpty();
    }

    @Test
    @DisplayName("check() - should reject a code of another type or without a type")
    void rejectsWrongType() {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("no-type", "me", null, 10, 1);

        assertRejected("email", PASSWORD_RESET);
        assertRejected("no-type", EMAIL);
    }

    @Test
    @DisplayName("check() - should reject an expired code")
    void rejectsExpired() {
        insertCode("email", "me", EMAIL, -1, 5);

        assertRejected("email", EMAIL);
    }

    @Test
    @DisplayName("check() - should reject a code when the user has a newer one of the type")
    void rejectsOlder() {
        insertCode("a-new", "me", EMAIL, 10, 1);
        insertCode("b-old", "me", EMAIL, 10, 2);
        insertCode("c-oldest", "me", EMAIL, 10, 3);

        assertRejected("b-old", EMAIL);
        assertRejected("c-oldest", EMAIL);
        assertThat(service.check("a-new", EMAIL)).contains("me");
    }

    @Test
    @DisplayName("check() - should ignore newer codes of another type, of another user or expired ones")
    void ignoresOtherNewerCodes() {
        insertCode("email", "me", EMAIL, 10, 5);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);
        insertCode("other", "other", EMAIL, 10, 1);
        insertCode("expired", "me", EMAIL, -1, 1);

        assertThat(service.check("email", EMAIL)).contains("me");
    }

    @Test
    @DisplayName("check() - should accept the first stored code when two were issued at the same time")
    void acceptsFirstOfTie() {
        LocalDateTime now = LocalDateTime.now();
        insertCode("a-first", "me", EMAIL, now.plusMinutes(10), now);
        insertCode("b-second", "me", EMAIL, now.plusMinutes(10), now);

        assertThat(service.check("a-first", EMAIL)).contains("me");
        assertRejected("b-second", EMAIL);
    }

    @Test
    @DisplayName("check() - should reject a code in another case, which MySQL finds")
    void rejectsOtherCase() {
        insertCode("code", "me", EMAIL, 10, 1);
        doReturn(repository.findByCode("code")).when(repository).findByCode("CODE");

        assertRejected("CODE", EMAIL);
    }

    @Test
    @DisplayName("check() - should fail for a code without an expiry")
    void failsWithoutExpiry() {
        insertCode("no-expiry", "me", EMAIL, null, LocalDateTime.now());

        assertThatThrownBy(() -> service.check("no-expiry", EMAIL)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("check() - should keep the code")
    void keepsCheckedCode() {
        insertCode("email", "me", EMAIL, 10, 1);

        assertThat(service.check("email", EMAIL)).contains("me");
        assertThat(service.check("email", EMAIL)).contains("me");
        assertThat(storedCodes()).containsExactly("email");
    }

    @Test
    @DisplayName("delete() - should delete only that code")
    void deletesCode() {
        insertCode("email", "me", EMAIL, 10, 1);
        insertCode("reset", "me", PASSWORD_RESET, 10, 1);

        service.delete("email");
        service.delete("unknown");

        assertThat(storedCodes()).containsExactly("reset");
    }

    @Test
    @DisplayName("issue() - should store nothing when it fails after saving")
    void issuesAllOrNothing() {
        doAnswer(failAfter(() -> insertCode("saved", "me", EMAIL, 10, 1))).when(repository).save(any());

        assertThatThrownBy(() -> service.issue("me", EMAIL, 10)).isInstanceOf(IllegalStateException.class);

        assertThat(storedCodes()).isEmpty();
    }

    @Test
    @DisplayName("delete() - should keep the code when it fails after deleting")
    void deletesAllOrNothing() {
        insertCode("email", "me", EMAIL, 10, 1);
        doAnswer(failAfter(this::deleteEverything)).when(repository).delete(any());

        assertThatThrownBy(() -> service.delete("email")).isInstanceOf(IllegalStateException.class);

        assertThat(storedCodes()).containsExactly("email");
    }

    private static Answer<Object> failAfter(Runnable write) {
        return call -> {
            write.run();
            throw new IllegalStateException("failed");
        };
    }

    @Test
    @DisplayName("clearExpired() - should delete the expired codes of everyone and keep the valid ones")
    void clearsExpired() {
        insertCode("mine", "me", EMAIL, -1, 5);
        insertCode("orphaned", null, EMAIL, -1, 5);
        insertCode("others", "other", PASSWORD_RESET, -1, 5);
        insertCode("valid", "me", EMAIL, 10, 5);

        service.clearExpired();

        assertThat(storedCodes()).containsExactly("valid");
    }

    @Test
    @DisplayName("clearExpired() - should delete no code when deleting one of them fails")
    void clearsAllOrNothing() {
        insertCode("first", "me", EMAIL, -1, 5);
        insertCode("second", "other", EMAIL, -1, 5);
        Mockito.doThrow(new IllegalStateException("delete failed")).when(repository)
                .delete(argThat(code -> code != null && code.getCode().equals("second")));

        assertThatThrownBy(() -> service.clearExpired()).isInstanceOf(IllegalStateException.class);

        assertThat(storedCodes()).containsExactly("first", "second");
    }

    @Test
    @DisplayName("clearExpired() - should fail for a code without an expiry and delete nothing")
    void clearsNothingWithoutExpiry() {
        insertCode("expired", "me", EMAIL, -1, 5);
        insertCode("no-expiry", "me", EMAIL, null, LocalDateTime.now());

        assertThatThrownBy(() -> service.clearExpired()).isInstanceOf(NullPointerException.class);

        assertThat(storedCodes()).containsExactly("expired", "no-expiry");
    }
}

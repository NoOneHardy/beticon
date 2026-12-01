package ch.no1hardy.service.verification.persistence;

import ch.no1hardy.service.shared.helper.TestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static ch.no1hardy.service.verification.VerificationCodeType.EMAIL;
import static org.assertj.core.api.Assertions.assertThat;

class VerificationCodeTest {
    private static VerificationCode validFor(int minutes) {
        return new VerificationCode("me", EMAIL, minutes);
    }

    @Test
    @DisplayName("VerificationCode() - should generate a code upon creation")
    void generatesCode() {
        assertThat(validFor(10).getCode()).hasSize(36);
    }

    @Test
    @DisplayName("VerificationCode() - should generate unique codes")
    void generatesUniqueCodes() {
        assertThat(validFor(10).getCode()).isNotEqualTo(validFor(10).getCode());
    }

    @Test
    @DisplayName("VerificationCode() - should expire after the valid minutes")
    void setsExpiry() {
        TestUtils.checkTime(() -> validFor(15), VerificationCode::getExpiresAt, true, 15);
    }

    @Test
    @DisplayName("VerificationCode() - should belong to the given user and type")
    void setsUserAndType() {
        assertThat(validFor(10)).extracting(VerificationCode::getUserId, VerificationCode::getType)
                .containsExactly("me", EMAIL);
    }

    @Test
    @DisplayName("isExpired() - should be true after the expiry only")
    void expires() {
        assertThat(validFor(-1).isExpired()).isTrue();
        assertThat(validFor(1).isExpired()).isFalse();
    }
}

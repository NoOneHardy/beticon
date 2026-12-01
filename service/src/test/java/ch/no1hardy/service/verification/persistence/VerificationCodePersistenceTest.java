package ch.no1hardy.service.verification.persistence;

import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationModuleTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;

import static ch.no1hardy.service.verification.VerificationCodeType.EMAIL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationCodePersistenceTest extends VerificationModuleTestBase {
    @Autowired
    private VerificationCodeRepository repository;

    @ParameterizedTest
    @CsvSource({"EMAIL, 0", "PASSWORD_RESET, 1"})
    @DisplayName("save() - should store the user id in user_id and the type as its ordinal")
    void mapsColumns(VerificationCodeType type, int ordinal) {
        VerificationCode code = repository.save(new VerificationCode("me", type, 10));

        Map<String, Object> row = jdbcTemplate.queryForMap("select * from verification_code");
        assertThat(row.get("id")).isEqualTo(code.getId());
        assertThat(row.get("code")).isEqualTo(code.getCode());
        assertThat(row.get("user_id")).isEqualTo("me");
        assertThat(((Number) row.get("type")).intValue()).isEqualTo(ordinal);
        assertThat(row.get("expires_at")).isNotNull();
    }

    @Test
    @DisplayName("findByCode() - should read the stored code")
    void readsCode() {
        insertCode("stored", "me", EMAIL, 10, 1);
        insertCode("another", "me", EMAIL, 10, 1);

        assertThat(repository.findByCode("stored")).hasValueSatisfying(code -> {
            assertThat(code.getCode()).isEqualTo("stored");
            assertThat(code.getUserId()).isEqualTo("me");
            assertThat(code.getType()).isEqualTo(EMAIL);
        });
    }

    @Test
    @DisplayName("save() - should be rejected by the foreign key for an unknown user")
    void keepsForeignKey() {
        assertThatThrownBy(() -> repository.save(new VerificationCode("unknown", EMAIL, 10)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(storedCodes()).isEmpty();
    }

    @Test
    @DisplayName("type - should accept an ordinal beyond the stale check range without a schema change")
    void acceptsNewOrdinal() {
        assertThat(
                jdbcTemplate.update(
                        "insert into verification_code (id, created_at, updated_at, type) values ('v1', now(), now(), 2)"
                )
        ).isEqualTo(1);
    }
}

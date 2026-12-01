package ch.no1hardy.service.user.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class FirstnameTest {
    @ParameterizedTest
    @ValueSource(ints = {2, 25})
    @DisplayName("should accept 2 to 25 characters")
    void acceptsLength(int length) {
        assertThat(new Firstname("a".repeat(length)).value()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("should reject fewer than 2 characters")
    void rejectsShort(int length) {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Firstname("a".repeat(length)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("firstname must be at least 2 characters long");
                    assertThat(e.getDisplayMessage()).isEqualTo("Vorname muss mindestens 2 Zeichen lang sein.");
                });
    }

    @Test
    @DisplayName("should reject more than 25 characters")
    void rejectsLong() {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Firstname("a".repeat(26)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("firstname can only contain 25 characters");
                    assertThat(e.getDisplayMessage()).isEqualTo("Vorname darf maximal 25 Zeichen enthalten.");
                });
    }
}

package ch.no1hardy.service.user.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PasswordTest {
    @ParameterizedTest
    @ValueSource(ints = {8, 50})
    @DisplayName("should accept 8 to 50 characters")
    void acceptsLength(int length) {
        assertThat(new Password("a".repeat(length)).value()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 7})
    @DisplayName("should reject fewer than 8 characters")
    void rejectsShort(int length) {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Password("a".repeat(length)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("password must be at least 8 characters long");
                    assertThat(e.getDisplayMessage()).isEqualTo("Passwort muss mindestens 8 Zeichen lang sein.");
                });
    }

    @Test
    @DisplayName("should reject more than 50 characters")
    void rejectsLong() {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Password("a".repeat(51)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("password can only contain 50 characters");
                    assertThat(e.getDisplayMessage()).isEqualTo("Passwort darf maximal 50 Zeichen enthalten.");
                });
    }
}

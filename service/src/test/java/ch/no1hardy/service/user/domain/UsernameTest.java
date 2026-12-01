package ch.no1hardy.service.user.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class UsernameTest {
    @ParameterizedTest
    @ValueSource(ints = {5, 25})
    @DisplayName("should accept 5 to 25 characters")
    void acceptsLength(int length) {
        assertThat(new Username("a".repeat(length)).value()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 4})
    @DisplayName("should reject fewer than 5 characters")
    void rejectsShort(int length) {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Username("a".repeat(length)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("username must be at least 5 characters long");
                    assertThat(e.getDisplayMessage()).isEqualTo("Benutzername muss mindestens 5 Zeichen lang sein.");
                });
    }

    @Test
    @DisplayName("should reject more than 25 characters")
    void rejectsLong() {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new Username("a".repeat(26)))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo("username can only contain 25 characters");
                    assertThat(e.getDisplayMessage()).isEqualTo("Benutzername darf maximal 25 Zeichen enthalten.");
                });
    }
}

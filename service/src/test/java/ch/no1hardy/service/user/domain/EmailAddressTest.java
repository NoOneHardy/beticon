package ch.no1hardy.service.user.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class EmailAddressTest {
    private static final String LONGEST = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa@host.com";

    @ParameterizedTest
    @ValueSource(strings = {
            "a@b.c1",
            "test_123@no1hardy.ch",
            "test-123@no1hardy.ch",
            "test.123@no1hardy.ch",
            "test@no1hardy.c1h",
            "test@mail.no1-hardy.ch",
            LONGEST
    })
    @DisplayName("should accept letters, digits, dots, dashes and, before the @, underscores")
    void acceptsAddress(String address) {
        assertThat(new EmailAddress(address).value()).isEqualTo(address);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Test@no1hardy.ch", "test@NO1HARDY.CH"})
    @DisplayName("should accept uppercase letters (#573)")
    void acceptsUppercase(String address) {
        assertThat(new EmailAddress(address).value()).isEqualTo(address);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid-email-format",
            "test!@no1hardy-asdf1234.ch",
            "test123@no1hardy!.ch",
            "test@host",
            "@host.ch",
            "test@host.c",
            "te st@host.ch",
            "test@under_score.ch",
            " test@host.ch"
    })
    @DisplayName("should reject any other format")
    void rejectsFormat(String address) {
        assertRejected(address, "Invalid email format", "Ungültiges Email-Format");
    }

    @ParameterizedTest
    @CsvSource({
            "'', email must be at least 5 characters long, Email muss mindestens 5 Zeichen lang sein.",
            "@b.c, email must be at least 5 characters long, Email muss mindestens 5 Zeichen lang sein.",
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa@host.com, email can only contain 50 characters," +
                    " Email darf maximal 50 Zeichen enthalten."
    })
    @DisplayName("should reject a length outside 5 to 50 before the format")
    void rejectsLength(String address, String message, String displayMessage) {
        assertRejected(address, message, displayMessage);
    }

    private void assertRejected(String address, String message, String displayMessage) {
        assertThatExceptionOfType(UserValidationException.class).isThrownBy(() -> new EmailAddress(address))
                .satisfies(e -> {
                    assertThat(e.getMessage()).isEqualTo(message);
                    assertThat(e.getDisplayMessage()).isEqualTo(displayMessage);
                });
    }
}

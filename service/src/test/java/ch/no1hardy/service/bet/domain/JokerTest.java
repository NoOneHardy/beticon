package ch.no1hardy.service.bet.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JokerTest {
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("of(Integer) - should keep a multiplier of 1 to 3")
    void keepsValidMultiplier(int multiplier) {
        assertThat(Joker.of(multiplier)).contains(new Joker(multiplier));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 4})
    @DisplayName("of(Integer) - should take a multiplier outside 1 to 3 as 1")
    void normalizesMultiplier(int multiplier) {
        assertThat(Joker.of(multiplier)).contains(new Joker(1));
    }

    @Test
    @DisplayName("of(Integer) - should give no joker for a missing multiplier")
    void givesNoJokerForMissingMultiplier() {
        assertThat(Joker.of(null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 4})
    @DisplayName("Joker(int) - should reject a multiplier outside 1 to 3")
    void rejectsInvalidMultiplier(int multiplier) {
        assertThatThrownBy(() -> new Joker(multiplier)).isInstanceOf(IllegalArgumentException.class);
    }
}

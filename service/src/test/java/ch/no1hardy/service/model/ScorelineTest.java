package ch.no1hardy.service.model;

import ch.no1hardy.service.model.game.Scoreline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class ScorelineTest {
    @Test
    @DisplayName("of() - should take both goals")
    void takesBothGoals() {
        assertThat(Scoreline.of(2, 3)).contains(new Scoreline(2, 3));
        assertThat(Scoreline.of(0, 0)).contains(new Scoreline(0, 0));
    }

    @Test
    @DisplayName("of() - should count a missing score as 0 when the other one is set")
    void countsMissingScoreAsZero() {
        assertThat(Scoreline.of(null, 2)).contains(new Scoreline(0, 2));
        assertThat(Scoreline.of(2, null)).contains(new Scoreline(2, 0));
    }

    @Test
    @DisplayName("of() - should be empty when no score is set")
    void isEmptyWithoutGoals() {
        assertThat(Scoreline.of(null, null)).isEmpty();
    }

    @Test
    @DisplayName("of() - should be empty when a score is negative")
    void isEmptyForNegativeGoals() {
        assertThat(Scoreline.of(-4, 1)).isEmpty();
        assertThat(Scoreline.of(1, -4)).isEmpty();
        assertThat(Scoreline.of(-1, null)).isEmpty();
        assertThat(Scoreline.of(null, -1)).isEmpty();
    }
}

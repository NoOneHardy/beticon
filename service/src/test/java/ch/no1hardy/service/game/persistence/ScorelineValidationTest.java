package ch.no1hardy.service.game.persistence;

import ch.no1hardy.service.game.Scoreline;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ScorelineValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void beforeAll() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void afterAll() {
        factory.close();
    }

    private static <T> Set<String> invalidPaths(T entity) {
        return validator.validate(entity).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Score - should reject a Result without home goals")
    void shouldRejectResultWithoutHomeGoals() {
        Score result = new Score();
        result.setScoreline(new Scoreline(null, 1));

        assertTrue(invalidPaths(result).contains("scoreline.home"));
    }

    @Test
    @DisplayName("Score - should accept a Result with both goals")
    void shouldAcceptResultWithBothGoals() {
        Score result = new Score();
        result.setScoreline(new Scoreline(0, 0));

        assertFalse(invalidPaths(result).stream().anyMatch(path -> path.startsWith("scoreline")));
    }

    @Test
    @DisplayName("Score - should reject a Result with negative goals")
    void shouldRejectResultWithNegativeGoals() {
        Score result = new Score();
        result.setScoreline(new Scoreline(-1, -2));

        assertTrue(invalidPaths(result).containsAll(Set.of("scoreline.home", "scoreline.guest")));
    }
}

package ch.no1hardy.service.game;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.Optional;

@Embeddable
public record Scoreline(@NotNull @PositiveOrZero Integer home, @NotNull @PositiveOrZero Integer guest) {
    /**
     * The Scoreline of entered goals, where a missing score counts as 0. Empty when both are missing or one is negative.
     */
    public static Optional<Scoreline> of(Integer home, Integer guest) {
        if (isBlank(home, guest)) return Optional.empty();

        Scoreline scoreline = new Scoreline(home == null ? 0 : home, guest == null ? 0 : guest);
        return scoreline.home < 0 || scoreline.guest < 0 ? Optional.empty() : Optional.of(scoreline);
    }

    public static boolean isBlank(Integer home, Integer guest) {
        return home == null && guest == null;
    }

    public boolean homeWins() {
        return home > guest;
    }

    public boolean guestWins() {
        return guest > home;
    }

    public boolean isTie() {
        return home.equals(guest);
    }

    public int total() {
        return home + guest;
    }
}

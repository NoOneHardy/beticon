package ch.no1hardy.service.bet.domain;

import java.util.Optional;

public record Joker(int multiplier) {
    public Joker {
        if (!isAllowed(multiplier)) throw new IllegalArgumentException("A Joker is 1, 2 or 3, not " + multiplier);
    }

    public static Optional<Joker> of(Integer multiplier) {
        return Optional.ofNullable(multiplier).map(value -> new Joker(isAllowed(value) ? value : 1));
    }

    private static boolean isAllowed(int multiplier) {
        return multiplier >= 1 && multiplier <= 3;
    }
}

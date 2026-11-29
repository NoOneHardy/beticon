package ch.no1hardy.service.game;

public record JokerQuota(
        Integer remainingDoubleJokers,
        Integer remainingTripleJokers,
        Integer doubleJokerLimit,
        Integer tripleJokerLimit
) {
}

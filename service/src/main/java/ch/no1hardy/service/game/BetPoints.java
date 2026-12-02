package ch.no1hardy.service.game;

public record BetPoints(
        int correctWinner,
        int correctGoalsHome,
        int correctGoalsGuest,
        int correctGoalsTotal,
        int joker,
        int total
) {
}

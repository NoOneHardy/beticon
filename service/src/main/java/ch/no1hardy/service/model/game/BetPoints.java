package ch.no1hardy.service.model.game;

public record BetPoints(
        int correctWinner,
        int correctGoalsHome,
        int correctGoalsGuest,
        int correctGoalsTotal,
        int joker,
        int total
) {
}

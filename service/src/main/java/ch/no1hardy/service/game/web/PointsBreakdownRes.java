package ch.no1hardy.service.game.web;

public record PointsBreakdownRes(
        Integer correctWinner,
        Integer correctGoalsHome,
        Integer correctGoalsGuest,
        Integer correctGoalsTotal,
        int joker,
        int total
) {
}

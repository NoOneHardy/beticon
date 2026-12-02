package ch.no1hardy.service.dashboard.web;

public record Statistics(
        Integer totalGoalsBet,
        Integer exactBets,
        Integer wastedJokers
) {
}

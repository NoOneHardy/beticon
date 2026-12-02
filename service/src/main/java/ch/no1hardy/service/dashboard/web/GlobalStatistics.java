package ch.no1hardy.service.dashboard.web;

public record GlobalStatistics(
        Integer totalPoints,
        Integer exactBets,
        Integer wastedJokers
) {
}

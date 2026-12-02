package ch.no1hardy.service.game.web;

public record BetRes(
        String id,
        String gameId,
        Integer scoreTeamHome,
        Integer scoreTeamGuest,
        Integer joker,
        PointsBreakdownRes points
) {
}

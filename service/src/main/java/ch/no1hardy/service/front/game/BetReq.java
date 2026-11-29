package ch.no1hardy.service.front.game;

public record BetReq(
        String game,
        Integer scoreTeamHome,
        Integer scoreTeamGuest,
        Integer joker
) {
}

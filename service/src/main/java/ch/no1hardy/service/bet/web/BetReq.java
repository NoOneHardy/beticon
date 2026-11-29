package ch.no1hardy.service.bet.web;

public record BetReq(
        String game,
        Integer scoreTeamHome,
        Integer scoreTeamGuest,
        Integer joker
) {
}

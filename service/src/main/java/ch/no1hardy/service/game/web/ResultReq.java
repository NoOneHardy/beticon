package ch.no1hardy.service.game.web;

public record ResultReq(
        String game,
        Integer scoreTeamHome,
        Integer scoreTeamGuest
) {
}

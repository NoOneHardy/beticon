package ch.no1hardy.service.game.web;

public record PreviousResultRes(
        String id,
        Integer scoreTeamHome,
        Integer scoreTeamGuest
) {
}

package ch.no1hardy.service.game.web;

import ch.no1hardy.service.team.TeamRes;

public record PreviousGameRes(
        String id,
        TeamRes teamHome,
        TeamRes teamGuest,
        PreviousResultRes result,
        String group
) {
}

package ch.no1hardy.service.game.web;

import ch.no1hardy.service.team.TeamRes;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.util.List;

public record ExtendedTeamRes(
        @JsonUnwrapped TeamRes team,
        List<PreviousGameRes> previousGames
) {
}

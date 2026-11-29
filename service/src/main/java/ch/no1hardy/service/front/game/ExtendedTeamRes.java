package ch.no1hardy.service.front.game;

import ch.no1hardy.service.front.team.TeamRes;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.util.List;

/**
 * The Team's fields are serialized next to the previous Games, not nested.
 */
public record ExtendedTeamRes(
        @JsonUnwrapped TeamRes team,
        List<PreviousGameRes> previousGames
) {
}

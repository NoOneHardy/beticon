package ch.no1hardy.service.game.mapping;

import ch.no1hardy.service.team.TeamRes;
import ch.no1hardy.service.game.persistence.Game;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The Teams of the Games being mapped, loaded at once, with all Games these Teams play.
 */
public record GameTeams(Map<String, TeamRes> teamsById, List<Game> games) {
    TeamRes team(String id) {
        return teamsById.get(id);
    }

    List<Game> previousGamesOf(String teamId) {
        return Stream.concat(
                games.stream().filter(game -> teamId.equals(game.getTeamHomeId())),
                games.stream().filter(game -> teamId.equals(game.getTeamGuestId()))
        )
                .filter(Game::isGroupPhase)
                .filter(Game::hasResult)
                .toList();
    }
}

package ch.no1hardy.service.game.service;

import ch.no1hardy.service.team.TeamRes;
import ch.no1hardy.service.game.persistence.Game;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record TeamResponseContext(Map<String, TeamRes> teamsById, List<Game> games) {
    public TeamRes team(String id) {
        return teamsById.get(id);
    }

    public List<Game> previousGamesOf(String teamId) {
        return Stream.concat(
                games.stream().filter(game -> teamId.equals(game.getTeamHomeId())),
                games.stream().filter(game -> teamId.equals(game.getTeamGuestId()))
        )
                .filter(Game::isGroupPhase)
                .filter(Game::hasResult)
                .toList();
    }
}

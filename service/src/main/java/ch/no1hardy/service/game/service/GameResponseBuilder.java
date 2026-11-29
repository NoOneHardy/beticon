package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.web.CardGroupRes;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.mapping.GameData;
import ch.no1hardy.service.game.mapping.GameMapper;
import ch.no1hardy.service.game.mapping.GameTeams;
import ch.no1hardy.service.game.mapping.GroupMapper;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.persistence.Group;
import ch.no1hardy.service.team.TeamService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Builds the Game and Group responses, with the data of other modules loaded once per response.
 */
@Service
@AllArgsConstructor
public class GameResponseBuilder {
    private final GameRepository gameRepository;
    private final GameMapper gameMapper;
    private final GroupMapper groupMapper;
    private final TeamService teamService;
    private final AuthService authService;
    private final BetLookup betLookup;
    private final PointsLookup pointsLookup;

    public BetGameRes toDto(Game game) {
        return toDto(List.of(game)).getFirst();
    }

    public List<BetGameRes> toDto(List<Game> games) {
        try {
            return gameMapper.toDto(games, loadData(games));
        } catch (NotLoggedInException e) {
            // keeps the answer of GET /game without a login at 500
            throw new RuntimeException(e);
        }
    }

    public GroupRes toDto(Group group) {
        return groupMapper.toDto(
                group, betLookup.getJokerQuota(authService.getLoggedInUserId()), loadData(group.getGames())
        );
    }

    public List<CardGroupRes> toCards(List<Group> groups) {
        List<Game> games = groups.stream().flatMap(group -> group.getGames().stream()).toList();
        GameTeams teams = new GameTeams(teamService.getTeamsById(teamIdsOf(games)), List.of());
        GameData data = new GameData(teams, loadBets(games), Map.of());
        return groups.stream().map(group -> groupMapper.toCard(group, data)).toList();
    }

    private GameData loadData(List<Game> games) {
        Map<String, PlacedBet> bets = loadBets(games);
        List<String> betIds = bets.values().stream().map(PlacedBet::id).toList();
        return new GameData(loadTeams(games), bets, pointsLookup.getPointsByBetId(betIds));
    }

    private Map<String, PlacedBet> loadBets(List<Game> games) {
        if (games.isEmpty()) return Map.of();

        String userId = authService.getLoggedInUserId().orElseThrow(NotLoggedInException::new);
        return betLookup.getBetsByGameId(userId, games.stream().map(Game::getId).toList());
    }

    private GameTeams loadTeams(List<Game> games) {
        Set<String> teamIds = teamIdsOf(games);
        List<Game> gamesOfTeams = gameRepository.findAllByTeamHomeIdInOrTeamGuestIdInOrderById(teamIds, teamIds);
        teamIds.addAll(teamIdsOf(gamesOfTeams));
        return new GameTeams(teamService.getTeamsById(teamIds), gamesOfTeams);
    }

    private Set<String> teamIdsOf(List<Game> games) {
        return games.stream().flatMap(Game::teamIds).collect(Collectors.toCollection(HashSet::new));
    }
}

package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.web.CardGroupRes;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.mapping.GameMapper;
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
            // keeps the answer of GET /game without a login at 500 (#554)
            throw new RuntimeException(e);
        }
    }

    public int countWithoutBet(List<Game> games) {
        return games.size() - loadBets(games).size();
    }

    public GroupRes toDto(Group group) {
        return groupMapper.toDto(
                group, betLookup.getJokerQuota(authService.getLoggedInUserId()), loadData(group.getGames())
        );
    }

    public List<CardGroupRes> toCards(List<Group> groups) {
        List<Game> games = groups.stream().flatMap(group -> group.getGames().stream()).toList();
        TeamResponseContext teams = new TeamResponseContext(teamService.getTeamsById(teamIdsOf(games)), List.of());
        GameResponseContext data = new GameResponseContext(teams, loadBets(games), Map.of());
        return groups.stream().map(group -> groupMapper.toCard(group, data)).toList();
    }

    private GameResponseContext loadData(List<Game> games) {
        Map<String, PlacedBet> bets = loadBets(games);
        List<String> betIds = bets.values().stream().map(PlacedBet::id).toList();
        return new GameResponseContext(loadTeams(games), bets, pointsLookup.getPointsByBetId(betIds));
    }

    private Map<String, PlacedBet> loadBets(List<Game> games) {
        if (games.isEmpty()) return Map.of();

        String userId = authService.getLoggedInUserId().orElseThrow(NotLoggedInException::new);
        return betLookup.getBetsByGameId(userId, games.stream().map(Game::getId).toList());
    }

    private TeamResponseContext loadTeams(List<Game> games) {
        Set<String> teamIds = teamIdsOf(games);
        List<Game> gamesOfTeams = gameRepository.findAllByTeamHomeIdInOrTeamGuestIdInOrderById(teamIds, teamIds);
        teamIds.addAll(teamIdsOf(gamesOfTeams));
        return new TeamResponseContext(teamService.getTeamsById(teamIds), gamesOfTeams);
    }

    private Set<String> teamIdsOf(List<Game> games) {
        return games.stream().flatMap(Game::teamIds).collect(Collectors.toCollection(HashSet::new));
    }
}

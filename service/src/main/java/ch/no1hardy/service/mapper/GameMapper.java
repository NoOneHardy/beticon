package ch.no1hardy.service.mapper;

import ch.no1hardy.service.shared.mapping.EntityMapper;
import ch.no1hardy.service.front.game.*;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.GameRepository;
import ch.no1hardy.service.model.game.PointsBreakdown;
import ch.no1hardy.service.model.game.Score;
import ch.no1hardy.service.model.group.GroupRepository;
import ch.no1hardy.service.front.team.TeamRes;
import ch.no1hardy.service.model.user.UserRepository;
import ch.no1hardy.service.service.TeamService;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        uses = {
                GroupRepository.class,
                UserHelper.class,
                UserRepository.class}
)
public abstract class GameMapper implements EntityMapper<Game, GameReq, BetGameRes> {
    @Autowired
    private TeamService teamService;
    @Autowired
    private GameRepository gameRepository;

    @Override
    public BetGameRes toDto(Game game) {
        return game == null ? null : toDto(game, loadTeams(List.of(game)));
    }

    @Override
    public List<BetGameRes> toDto(List<Game> games) {
        if (games == null) return null;

        GameTeams teams = loadTeams(games);
        return games.stream().map(game -> toDto(game, teams)).toList();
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

    @Override
    @Mapping(target = "teamHomeId", source = "teamHome", qualifiedByName = "knownTeamId")
    @Mapping(target = "teamGuestId", source = "teamGuest", qualifiedByName = "knownTeamId")
    public abstract Game toEntity(GameReq dto);

    @Override
    @InheritConfiguration(name = "toEntity")
    public abstract void update(GameReq dto, @MappingTarget Game entity);

    /**
     * An unknown id becomes null, so it fails like a missing one instead of on the foreign key.
     */
    @Named("knownTeamId")
    protected String knownTeamId(String id) {
        return teamService.getTeamsById(List.of(id)).keySet().stream().findFirst().orElse(null);
    }

    @Mapping(target = "gameId", source = "game", qualifiedByName = "getGameId")
    @Mapping(target = "points", expression = "java(toPointsBreakdownRes(entity.pointsBreakdown().orElse(null)))")
    public abstract BetRes toDto(Bet entity);

    @Mapping(target = "bet", source = "bets", qualifiedByName = "getUserBet")
    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "groupName", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toExtendedTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toExtendedTeam")
    protected abstract BetGameRes toDto(Game game, @Context GameTeams teams);

    @Named("toExtendedTeam")
    protected ExtendedTeamRes toExtendedTeam(String teamId, @Context GameTeams teams) {
        return new ExtendedTeamRes(
                teams.team(teamId),
                teams.previousGamesOf(teamId).stream().map(game -> toPreviousGameDto(game, teams)).toList()
        );
    }

    @Mapping(target = "group", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toTeam")
    @Mapping(target = "result", qualifiedByName = "toPreviousResult")
    protected abstract PreviousGameRes toPreviousGameDto(Game game, @Context GameTeams teams);

    @Named("toTeam")
    protected TeamRes toTeam(String teamId, @Context GameTeams teams) {
        return teams.team(teamId);
    }

    /**
     * The Result of a previous Game is sent without its Game's id.
     */
    @Named("toPreviousResult")
    @Mapping(target = "gameId", ignore = true)
    protected abstract ScoreRes toPreviousResult(Score entity);

    @Mapping(target = "gameId", source = "game", qualifiedByName = "getGameId")
    public abstract ScoreRes toDto(Score entity);

    /**
     * The Game is not looked up from the request: the caller sets the Game the Result was entered for.
     */
    @Mapping(target = "game", ignore = true)
    @Mapping(target = "scoreline", expression = "java(dto.scoreline())")
    public abstract Score toEntity(ResultReq dto);

    /**
     * The Game and User are not looked up from the request: the caller sets the Game bet on and the logged-in User.
     */
    @Mapping(target = "game", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "scoreline", expression = "java(dto.scoreline())")
    @Mapping(target = "joker", expression = "java(dto.normalizedJoker())")
    public abstract Bet toEntity(BetReq dto);

    @Mapping(target = "correctWinner", source = "correctWinner", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsHome", source = "correctGoalsHome", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsGuest", source = "correctGoalsGuest", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsTotal", source = "correctGoalsTotal", qualifiedByName = "nullIfZero")
    @Mapping(target = "total", expression = "java(breakdown.total())")
    public abstract PointsBreakdownRes toPointsBreakdownRes(PointsBreakdown breakdown);

    @Named("nullIfZero")
    protected Integer nullIfZero(int value) {
        return value > 0 ? value : null;
    }

    @Named("getGameId")
    protected String getId(Game game) {
        return game.getId();
    }
}

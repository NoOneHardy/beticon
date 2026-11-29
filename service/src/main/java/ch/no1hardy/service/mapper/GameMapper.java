package ch.no1hardy.service.mapper;

import ch.no1hardy.service.front.game.BetGameRes;
import ch.no1hardy.service.front.game.BetRes;
import ch.no1hardy.service.front.game.ExtendedTeamRes;
import ch.no1hardy.service.front.game.GameReq;
import ch.no1hardy.service.front.game.PointsBreakdownRes;
import ch.no1hardy.service.front.game.PreviousGameRes;
import ch.no1hardy.service.front.game.ResultReq;
import ch.no1hardy.service.front.game.ScoreRes;
import ch.no1hardy.service.model.game.BetPoints;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.PlacedBet;
import ch.no1hardy.service.model.game.Score;
import ch.no1hardy.service.model.group.GroupRepository;
import ch.no1hardy.service.team.TeamRes;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValueCheckStrategy;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        uses = GroupRepository.class
)
public abstract class GameMapper {
    /**
     * The Team ids are not taken from the request: the caller sets those of known Teams.
     */
    @Mapping(target = "teamHomeId", ignore = true)
    @Mapping(target = "teamGuestId", ignore = true)
    public abstract Game toEntity(GameReq dto);

    /**
     * The Game is not looked up from the request: the caller sets the Game the Result was entered for.
     */
    @Mapping(target = "game", ignore = true)
    @Mapping(target = "scoreline", expression = "java(dto.scoreline())")
    public abstract Score toEntity(ResultReq dto);

    @Mapping(target = "bet", expression = "java(toDto(data.betOn(game), data))")
    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "groupName", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toExtendedTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toExtendedTeam")
    public abstract BetGameRes toDto(Game game, @Context GameData data);

    public abstract List<BetGameRes> toDto(List<Game> games, @Context GameData data);

    @Mapping(target = "points", expression = "java(toDto(data.pointsOf(bet)))")
    protected abstract BetRes toDto(PlacedBet bet, @Context GameData data);

    @Mapping(target = "correctWinner", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsHome", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsGuest", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsTotal", qualifiedByName = "nullIfZero")
    protected abstract PointsBreakdownRes toDto(BetPoints points);

    @Mapping(target = "gameId", source = "game.id")
    protected abstract ScoreRes toDto(Score entity);

    @Named("toExtendedTeam")
    protected ExtendedTeamRes toExtendedTeam(String teamId, @Context GameData data) {
        return new ExtendedTeamRes(
                data.teams().team(teamId),
                data.teams().previousGamesOf(teamId).stream().map(game -> toPreviousGameDto(game, data)).toList()
        );
    }

    @Mapping(target = "group", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toTeam")
    @Mapping(target = "result", qualifiedByName = "toPreviousResult")
    protected abstract PreviousGameRes toPreviousGameDto(Game game, @Context GameData data);

    @Named("toTeam")
    protected TeamRes toTeam(String teamId, @Context GameData data) {
        return data.teams().team(teamId);
    }

    @Named("toPreviousResult")
    @Mapping(target = "gameId", ignore = true)
    protected abstract ScoreRes toPreviousResult(Score entity);

    @Named("nullIfZero")
    protected Integer nullIfZero(int value) {
        return value > 0 ? value : null;
    }
}

package ch.no1hardy.service.game.mapping;

import ch.no1hardy.service.game.service.GameResponseContext;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.web.BetRes;
import ch.no1hardy.service.game.web.ExtendedTeamRes;
import ch.no1hardy.service.game.web.GameReq;
import ch.no1hardy.service.game.web.PointsBreakdownRes;
import ch.no1hardy.service.game.web.PreviousGameRes;
import ch.no1hardy.service.game.web.ScoreRes;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.GroupRepository;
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
    @Mapping(target = "teamHomeId", ignore = true)
    @Mapping(target = "teamGuestId", ignore = true)
    public abstract Game toEntity(GameReq dto);

    @Mapping(target = "bet", expression = "java(toDto(data.betOn(game), data))")
    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "groupName", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toExtendedTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toExtendedTeam")
    public abstract BetGameRes toDto(Game game, @Context GameResponseContext data);

    public abstract List<BetGameRes> toDto(List<Game> games, @Context GameResponseContext data);

    @Mapping(target = "scoreTeamHome", source = "scoreline.home")
    @Mapping(target = "scoreTeamGuest", source = "scoreline.guest")
    @Mapping(target = "points", expression = "java(toDto(data.pointsOf(bet)))")
    protected abstract BetRes toDto(PlacedBet bet, @Context GameResponseContext data);

    @Mapping(target = "correctWinner", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsHome", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsGuest", qualifiedByName = "nullIfZero")
    @Mapping(target = "correctGoalsTotal", qualifiedByName = "nullIfZero")
    protected abstract PointsBreakdownRes toDto(BetPoints points);

    @Mapping(target = "gameId", source = "game.id")
    protected abstract ScoreRes toDto(Score entity);

    @Named("toExtendedTeam")
    protected ExtendedTeamRes toExtendedTeam(String teamId, @Context GameResponseContext data) {
        return new ExtendedTeamRes(
                data.teams().team(teamId),
                data.teams().previousGamesOf(teamId).stream().map(game -> toPreviousGameDto(game, data)).toList()
        );
    }

    @Mapping(target = "group", source = "group.name")
    @Mapping(target = "teamHome", source = "teamHomeId", qualifiedByName = "toTeam")
    @Mapping(target = "teamGuest", source = "teamGuestId", qualifiedByName = "toTeam")
    @Mapping(target = "result", qualifiedByName = "toPreviousResult")
    protected abstract PreviousGameRes toPreviousGameDto(Game game, @Context GameResponseContext data);

    @Named("toTeam")
    protected TeamRes toTeam(String teamId, @Context GameResponseContext data) {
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

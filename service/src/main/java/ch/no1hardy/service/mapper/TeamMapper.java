package ch.no1hardy.service.mapper;

import ch.no1hardy.service.shared.mapping.EntityMapper;
import ch.no1hardy.service.front.game.PreviousGameRes;
import ch.no1hardy.service.front.team.ExtendedTeamRes;
import ch.no1hardy.service.front.team.TeamReq;
import ch.no1hardy.service.front.team.TeamRes;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.team.Team;
import ch.no1hardy.service.model.team.TeamRepository;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        uses = {TeamRepository.class}
)
public interface TeamMapper extends EntityMapper<Team, TeamReq, TeamRes> {
    @Mapping(target = "team", source = ".")
    ExtendedTeamRes toExtendedDto(Team entity);

    @Mapping(target = "group", source = "group.name")
    PreviousGameRes toPreviousGameDto(Game game);
}

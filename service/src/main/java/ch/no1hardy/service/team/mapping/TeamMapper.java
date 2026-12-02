package ch.no1hardy.service.team.mapping;

import ch.no1hardy.service.shared.mapping.EntityMapper;
import ch.no1hardy.service.team.web.TeamReq;
import ch.no1hardy.service.team.TeamRes;
import ch.no1hardy.service.team.persistence.Team;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface TeamMapper extends EntityMapper<Team, TeamReq, TeamRes> {
}

package ch.no1hardy.service.user.mapping;

import ch.no1hardy.service.user.UserPoints;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.persistence.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValueCheckStrategy;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface UserMapper {
    @Mapping(target = "email", ignore = true)
    void update(UserReq dto, @MappingTarget User entity);

    User toEntity(UserReq dto);

    @Mapping(target = "points", source = "points.total")
    @Mapping(target = "lastReviewedPoints", source = "points.lastReviewed")
    UserRes toDto(User user, UserPoints points);
}

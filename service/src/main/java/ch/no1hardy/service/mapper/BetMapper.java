package ch.no1hardy.service.mapper;

import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.model.game.Bet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface BetMapper {
    /**
     * The Game and User are not looked up from the request: the caller sets the Game bet on and the logged-in User.
     */
    @Mapping(target = "gameId", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "scoreline", expression = "java(dto.scoreline())")
    @Mapping(target = "joker", expression = "java(dto.normalizedJoker())")
    Bet toEntity(BetReq dto);
}

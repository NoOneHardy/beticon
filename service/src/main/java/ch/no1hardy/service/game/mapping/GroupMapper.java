package ch.no1hardy.service.game.mapping;

import ch.no1hardy.service.game.service.GameResponseContext;
import ch.no1hardy.service.game.web.CardGroupRes;
import ch.no1hardy.service.game.web.GroupReq;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.Group;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.game.PlacedBet;
import org.mapstruct.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        uses = GameMapper.class
)
public interface GroupMapper {
    Group toEntity(GroupReq dto);

    @Mapping(target = "percentage", source = "entity.games", qualifiedByName = "getPercentage")
    @Mapping(target = "lastSavedAt", source = "entity.games", qualifiedByName = "getLastSavedAt")
    @Mapping(target = "percentageResult", source = "entity.games", qualifiedByName = "getPercentageResult")
    @Mapping(target = "lastSavedAtResult", source = "entity.games", qualifiedByName = "getLastSavedAtResult")
    @Mapping(target = "jokerQuota", source = "jokerQuota")
    GroupRes toDto(Group entity, JokerQuota jokerQuota, @Context GameResponseContext data);

    @Mapping(target = "percentage", source = "games", qualifiedByName = "getPercentage")
    @Mapping(target = "percentageResult", source = "games", qualifiedByName = "getPercentageResult")
    @Mapping(target = "thumbnail", source = ".", qualifiedByName = "getThumbnail")
    CardGroupRes toCard(Group entity, @Context GameResponseContext data);

    @Named("getPercentage")
    default Double getPercentage(List<Game> games, @Context GameResponseContext data) {
        double betCount = games.stream().map(data::betOn).filter(Objects::nonNull).count();
        double gameCount = games.size();
        return gameCount == 0 ? 0.0 : betCount / gameCount * 100;
    }

    @Named("getLastSavedAt")
    default LocalDateTime getLastSavedAt(List<Game> games, @Context GameResponseContext data) {
        return games.stream()
                .map(data::betOn)
                .filter(Objects::nonNull)
                .map(PlacedBet::updatedAt)
                .max(LocalDateTime::compareTo)
                .orElse(null);
    }

    @Named("getPercentageResult")
    default Double getPercentageResult(List<Game> games) {
        double betCount = games.stream().map(Game::getResult).filter(Objects::nonNull).toList().size();
        double gameCount = games.size();
        return gameCount == 0 ? 0.0 : betCount / gameCount * 100;
    }

    @Named("getLastSavedAtResult")
    default LocalDateTime getLastSavedAtResult(List<Game> games) {
        List<Score> scores = games.stream().map(Game::getResult).filter(Objects::nonNull).toList();
        if (scores.isEmpty()) return null;
        return scores.stream()
                .map(Score::getUpdatedAt)
                .max(LocalDateTime::compareTo)
                .orElse(null);
    }

    @Named("getThumbnail")
    default List<String> getThumbnail(Group group, @Context GameResponseContext data) {
        if (group.getIsKnockout() && group.getThumbnail() != null) {
            return List.of(group.getThumbnail());
        }

        return group.getGames().stream()
                .flatMap(Game::teamIds)
                .distinct()
                .map(id -> data.teams().team(id).flag())
                .toList();
    }
}

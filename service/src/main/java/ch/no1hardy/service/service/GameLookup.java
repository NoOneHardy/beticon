package ch.no1hardy.service.service;

import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.GameInfo;
import ch.no1hardy.service.model.game.GameRepository;
import ch.no1hardy.service.model.game.Scoreline;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Game data for other modules. Apart from GameService, because the implementations of BetLookup and PointsLookup,
 * which GameService needs for its responses, look Games up here.
 */
@Service
@AllArgsConstructor
public class GameLookup {
    private final GameRepository repository;

    public Optional<GameInfo> findGame(String id) {
        return repository.findById(id).map(Game::toInfo);
    }

    /**
     * Games without a Result are left out.
     */
    public Map<String, Scoreline> getResultsByGameId(Collection<String> gameIds) {
        return repository.findAllById(gameIds).stream()
                .filter(game -> game.getResult() != null)
                .collect(Collectors.toMap(Game::getId, game -> game.getResult().getScoreline()));
    }
}

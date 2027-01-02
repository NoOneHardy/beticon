package ch.no1hardy.service.game;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class GameLookup {
    private final GameRepository repository;
    private final Clock clock;

    public Optional<GameInfo> findGame(String id) {
        return repository.findById(id).map(Game::toInfo);
    }

    public int countGroupStageGamesOpenForBetting() {
        LocalDateTime now = LocalDateTime.now(clock);
        return (int) repository.findAll().stream()
                .filter(Game::isActive)
                .filter(Game::isGroupPhase)
                .filter(game -> game.isOpenForBetting(now))
                .count();
    }

    public Map<String, Scoreline> getResultsByGameId(Collection<String> gameIds) {
        return repository.findAllById(gameIds).stream()
                .filter(game -> game.getResult() != null)
                .collect(Collectors.toMap(Game::getId, game -> game.getResult().getScoreline()));
    }
}

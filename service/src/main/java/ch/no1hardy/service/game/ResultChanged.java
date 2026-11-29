package ch.no1hardy.service.game;

import java.util.Optional;

public record ResultChanged(String gameId, Optional<Scoreline> result) {
}

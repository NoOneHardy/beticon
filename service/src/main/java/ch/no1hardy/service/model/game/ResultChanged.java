package ch.no1hardy.service.model.game;

import java.util.Optional;

/**
 * A Result was entered, or removed when it is empty. A correction is both, in this order. Published inside the
 * transaction of the Result entry.
 */
public record ResultChanged(String gameId, Optional<Scoreline> result) {
}

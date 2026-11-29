package ch.no1hardy.service.game;

import java.time.LocalDateTime;

public record PlacedBet(
        String id,
        String gameId,
        Scoreline scoreline,
        Integer joker,
        LocalDateTime updatedAt
) {
}

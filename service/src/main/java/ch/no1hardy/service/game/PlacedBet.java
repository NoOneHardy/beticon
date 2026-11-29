package ch.no1hardy.service.game;

import java.time.LocalDateTime;

public record PlacedBet(
        String id,
        String gameId,
        Integer scoreTeamHome,
        Integer scoreTeamGuest,
        Integer joker,
        LocalDateTime updatedAt
) {
}

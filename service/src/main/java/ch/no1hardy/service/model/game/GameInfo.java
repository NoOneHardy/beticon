package ch.no1hardy.service.model.game;

import java.time.LocalDateTime;
import java.util.Optional;

public record GameInfo(
        String id,
        String groupId,
        LocalDateTime timestamp,
        boolean isKnockout,
        String teamHomeId,
        String teamGuestId,
        Optional<Scoreline> result
) {
}

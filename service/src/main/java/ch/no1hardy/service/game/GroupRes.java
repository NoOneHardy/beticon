package ch.no1hardy.service.game;

import java.time.LocalDateTime;
import java.util.List;

public record GroupRes(
        String id,
        String name,
        Double percentage,
        Double percentageResult,
        LocalDateTime lastSavedAt,
        LocalDateTime lastSavedAtResult,
        JokerQuota jokerQuota,
        List<BetGameRes> games,
        Boolean isKnockout
) {
    public GroupRes {
        if (games == null) games = List.of();
        if (isKnockout == null) isKnockout = false;
    }
}

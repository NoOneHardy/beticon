package ch.no1hardy.service.game;

import java.util.Collection;
import java.util.Map;

/**
 * The Points breakdowns in Game and Group responses. Scoring depends on Games, so it is asked through this interface
 * (ADR 0006).
 */
public interface PointsLookup {
    /**
     * Bets on Games without a Result are left out.
     */
    Map<String, BetPoints> getPointsByBetId(Collection<String> betIds);
}

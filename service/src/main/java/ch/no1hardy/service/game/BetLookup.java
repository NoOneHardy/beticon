package ch.no1hardy.service.game;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * The Bet data in Game and Group responses. Bets depend on Games, so they are asked through this interface (ADR 0006).
 */
public interface BetLookup {
    /**
     * Games the user has not bet on are left out.
     */
    Map<String, PlacedBet> getBetsByGameId(String userId, Collection<String> gameIds);

    int countActiveBets(String userId);

    /**
     * A visitor who is not logged in still has every Joker.
     */
    JokerQuota getJokerQuota(Optional<String> userId);
}

package ch.no1hardy.service.game;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface BetLookup {
    Map<String, PlacedBet> getBetsByGameId(String userId, Collection<String> gameIds);

    int countActiveBets(String userId);

    JokerQuota getJokerQuota(Optional<String> userId);
}

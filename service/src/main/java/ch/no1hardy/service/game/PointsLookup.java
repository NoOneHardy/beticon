package ch.no1hardy.service.game;

import java.util.Collection;
import java.util.Map;

public interface PointsLookup {
    Map<String, BetPoints> getPointsByBetId(Collection<String> betIds);
}

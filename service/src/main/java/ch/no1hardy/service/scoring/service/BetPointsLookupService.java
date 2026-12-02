package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
class BetPointsLookupService implements PointsLookup {
    private final BetService betService;
    private final PointsBreakdownService pointsBreakdownService;

    @Override
    public Map<String, BetPoints> getPointsByBetId(Collection<String> betIds) {
        return pointsBreakdownService.getBreakdownsByBetId(betService.getBetsById(betIds)).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().toBetPoints()));
    }
}

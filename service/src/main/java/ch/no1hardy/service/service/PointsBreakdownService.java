package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.BetService;

import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.model.game.PointsBreakdown;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.model.game.Scoring;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PointsBreakdownService implements PointsLookup {
    private final BetService betService;
    private final GameLookup gameLookup;

    @Override
    public Map<String, BetPoints> getPointsByBetId(Collection<String> betIds) {
        return getBreakdownsByBetId(betService.getBetsById(betIds)).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().toBetPoints()));
    }

    public Map<String, PointsBreakdown> getBreakdownsByBetId(Collection<BetInfo> bets) {
        List<String> gameIds = bets.stream().map(BetInfo::gameId).distinct().toList();
        Map<String, Scoreline> results = gameLookup.getResultsByGameId(gameIds);
        return bets.stream()
                .filter(bet -> results.containsKey(bet.gameId()))
                .collect(
                        Collectors.toMap(
                                BetInfo::id,
                                bet -> Scoring.score(bet.scoreline(), results.get(bet.gameId()), bet.joker())
                        )
                );
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.model.game.PointsBreakdown;
import ch.no1hardy.service.game.Scoreline;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PointsBreakdownService implements PointsLookup {
    private final BetRepository betRepository;
    private final GameLookup gameLookup;

    @Override
    public Map<String, BetPoints> getPointsByBetId(Collection<String> betIds) {
        return getBreakdownsByBetId(betRepository.findAllById(betIds)).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().toBetPoints()));
    }

    /**
     * Bets on Games without a Result are left out.
     */
    public Map<String, PointsBreakdown> getBreakdownsByBetId(Collection<Bet> bets) {
        List<String> gameIds = bets.stream().map(Bet::getGameId).distinct().toList();
        Map<String, Scoreline> results = gameLookup.getResultsByGameId(gameIds);
        return bets.stream()
                .filter(bet -> results.containsKey(bet.getGameId()))
                .collect(Collectors.toMap(Bet::getId, bet -> bet.score(results.get(bet.getGameId()))));
    }
}

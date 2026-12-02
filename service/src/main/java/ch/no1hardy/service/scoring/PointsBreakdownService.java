package ch.no1hardy.service.scoring;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.scoring.domain.Scoring;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PointsBreakdownService {
    private final GameLookup gameLookup;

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

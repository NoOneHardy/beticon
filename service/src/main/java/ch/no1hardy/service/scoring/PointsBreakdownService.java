package ch.no1hardy.service.scoring;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.scoring.domain.Scoring;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PointsBreakdownService {
    private final GameLookup gameLookup;
    private final BetService betService;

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

    public ScoringStatistics getStatistics(String userId) {
        return getStatisticsOfEach(List.of(userId)).getFirst();
    }

    public ScoringStatistics getAverageStatistics(Collection<String> userIds) {
        return ScoringStatistics.averageOf(getStatisticsOfEach(userIds));
    }

    private List<ScoringStatistics> getStatisticsOfEach(Collection<String> userIds) {
        List<BetInfo> bets = betService.getActiveBetsOfUsers(userIds);
        Map<String, PointsBreakdown> breakdowns = getBreakdownsByBetId(bets);
        Map<String, List<PointsBreakdown>> scoredByUserId = bets.stream()
                .filter(bet -> breakdowns.containsKey(bet.id()))
                .collect(
                        Collectors.groupingBy(
                                BetInfo::userId,
                                Collectors.mapping(bet -> breakdowns.get(bet.id()), Collectors.toList())
                        )
                );
        return userIds.stream()
                .map(id -> ScoringStatistics.of(scoredByUserId.getOrDefault(id, List.of())))
                .toList();
    }

    public Optional<BetInfo> findBestBet(String userId) {
        List<BetInfo> bets = betService.getActiveBetsOfUsers(List.of(userId));
        Map<String, PointsBreakdown> breakdowns = getBreakdownsByBetId(bets);
        return bets.stream()
                .filter(bet -> breakdowns.containsKey(bet.id()) && breakdowns.get(bet.id()).total() > 0)
                .max(
                        Comparator.comparingInt((BetInfo bet) -> breakdowns.get(bet.id()).total())
                                .thenComparing(BetInfo::id)
                );
    }
}

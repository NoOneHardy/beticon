package ch.no1hardy.service.scoring;

import java.util.Collection;
import java.util.List;
import java.util.function.ToDoubleFunction;

public record ScoringStatistics(
        double exactBets,
        double pointsPerBet,
        double wastedJokers,
        double correctWinnerRate
) {
    static ScoringStatistics of(List<PointsBreakdown> scoredBets) {
        return new ScoringStatistics(
                scoredBets.stream().filter(PointsBreakdown::isExact).count(),
                average(scoredBets, PointsBreakdown::total),
                scoredBets.stream().filter(PointsBreakdown::isWastedJoker).count(),
                average(scoredBets, bet -> bet.hasCorrectWinner() ? 100 : 0)
        );
    }

    static ScoringStatistics averageOf(List<ScoringStatistics> statistics) {
        return new ScoringStatistics(
                average(statistics, ScoringStatistics::exactBets),
                average(statistics, ScoringStatistics::pointsPerBet),
                average(statistics, ScoringStatistics::wastedJokers),
                average(statistics, ScoringStatistics::correctWinnerRate)
        );
    }

    private static <T> double average(Collection<T> values, ToDoubleFunction<T> toNumber) {
        return values.stream().mapToDouble(toNumber).average().orElse(0);
    }
}

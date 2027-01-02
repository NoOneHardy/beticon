package ch.no1hardy.service.scoring;

import ch.no1hardy.service.game.BetPoints;

public record PointsBreakdown(
        int correctWinner,
        int correctGoalsHome,
        int correctGoalsGuest,
        int correctGoalsTotal,
        int joker
) {
    public int total() {
        return (correctWinner + correctGoalsHome + correctGoalsGuest + correctGoalsTotal) * joker;
    }

    public boolean hasCorrectWinner() {
        return correctWinner > 0;
    }

    public boolean isExact() {
        return correctGoalsHome > 0 && correctGoalsGuest > 0;
    }

    public boolean isWastedJoker() {
        return joker > 1 && total() == 0;
    }

    public BetPoints toBetPoints() {
        return new BetPoints(
                correctWinner, correctGoalsHome, correctGoalsGuest, correctGoalsTotal, joker, total()
        );
    }
}

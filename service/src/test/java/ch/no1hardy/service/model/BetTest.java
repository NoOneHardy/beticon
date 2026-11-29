package ch.no1hardy.service.model;

import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.PointsBreakdown;
import ch.no1hardy.service.model.game.Scoreline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BetTest {
    @Test
    @DisplayName("score(Scoreline) - should score the bet against the result")
    void shouldScoreBetAgainstResult() {
        Bet bet = new Bet();
        bet.setScoreline(new Scoreline(2, 3));
        bet.setJoker(2);

        assertEquals(new PointsBreakdown(5, 0, 2, 0, 2), bet.score(new Scoreline(1, 3)));
    }
}

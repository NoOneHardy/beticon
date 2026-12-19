package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.ResultChange;
import ch.no1hardy.service.game.ResultChanged;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.scoring.PointsRescored;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.scoring.ScoringModuleTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@RecordApplicationEvents
class ResultChangedListenerTest extends ScoringModuleTestBase {
    @Autowired
    private ApplicationEventPublisher publisher;
    @Autowired
    private PointsService pointsService;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private ApplicationEvents events;

    private BetInfo exact;
    private BetInfo winner;

    @BeforeEach
    void beforeEach() {
        exact = insertBet("me", "g1", 2, 1, 1);
        winner = insertBet("other", "g1", 1, 0, 2);
        when(betService.getBetsOfGame("g1")).thenReturn(List.of(exact, winner));
        when(userLookup.getActiveUserIds()).thenReturn(List.of("me", "other", "idle"));
    }

    private void enter(int home, int guest) {
        change(ResultChange.FIRST_ENTRY, home, guest);
    }

    private void change(ResultChange change, int home, int guest) {
        when(gameLookup.getResultsByGameId(any())).thenReturn(Map.of("g1", new Scoreline(home, guest)));
        publisher.publishEvent(new ResultChanged("g1", "r1", change));
    }

    private void remove() {
        when(gameLookup.getResultsByGameId(any())).thenReturn(Map.of());
        publisher.publishEvent(new ResultChanged("g1", "r1", ResultChange.REMOVAL));
    }

    private Map<String, PointsTotal> totals() {
        return pointsService.getTotalsByUserId(List.of("me", "other", "idle"));
    }

    @Test
    @DisplayName("should store the points of each bet of the game and the totals of their users")
    void storesPointsAndTotals() {
        enter(2, 1);

        assertThat(pointsOf(exact)).isEqualTo(10);
        assertThat(pointsOf(winner)).isEqualTo(10);
        assertThat(totals()).isEqualTo(
                Map.of("me", new PointsTotal(10, 0), "other", new PointsTotal(10, 0), "idle", new PointsTotal(0, 0))
        );
    }

    @Test
    @DisplayName("should sum a total over all bets of the user and replace a wrong one")
    void sumsOverAllBets() {
        storePoints(insertBet("me", "g2", 0, 0, 1), 7);
        storePoints(insertBet("other", "g2", 0, 0, 1), null);
        storeTotal("me", 99, 98);

        enter(2, 1);

        assertThat(totals().get("me")).isEqualTo(new PointsTotal(17, 99));
        assertThat(totals().get("other")).isEqualTo(new PointsTotal(10, 0));
    }

    @Test
    @DisplayName("should clear the points and lower the totals on a removed result")
    void clearsPoints() {
        enter(2, 1);
        remove();

        assertThat(pointsOf(exact)).isNull();
        assertThat(pointsOf(winner)).isNull();
        assertThat(totals().get("me")).isEqualTo(new PointsTotal(0, 10));
        assertThat(totals().get("other")).isEqualTo(new PointsTotal(0, 10));
    }

    @Test
    @DisplayName("should remember the totals without the points of the game on a correction")
    void rescoresCorrection() {
        enter(2, 1);
        change(ResultChange.CORRECTION, 1, 0);

        assertThat(pointsOf(exact)).isEqualTo(5);
        assertThat(pointsOf(winner)).isEqualTo(20);
        assertThat(totals().get("me")).isEqualTo(new PointsTotal(5, 0));
        assertThat(totals().get("other")).isEqualTo(new PointsTotal(20, 0));
    }

    @Test
    @DisplayName("should remember the totals under the old result on a modification")
    void rescoresModification() {
        enter(2, 1);
        change(ResultChange.MODIFICATION, 1, 0);

        assertThat(totals().get("me")).isEqualTo(new PointsTotal(5, 10));
        assertThat(totals().get("other")).isEqualTo(new PointsTotal(20, 10));
    }

    @Test
    @DisplayName("should remember the totals before the change for active users, also without a bet on the game")
    void snapshotsActiveUsers() {
        when(userLookup.getActiveUserIds()).thenReturn(List.of("me", "idle"));
        storeTotal("other", 4, 3);
        storeTotal("idle", 6, 5);

        enter(2, 1);

        assertThat(totals().get("other").lastReviewed()).isEqualTo(3);
        assertThat(totals().get("idle")).isEqualTo(new PointsTotal(6, 6));
    }

    @Test
    @DisplayName("should leave users without a bet on the game and the points of other games alone")
    void leavesOthersAlone() {
        BetInfo otherGame = insertBet("me", "g2", 0, 0, 1);
        storePoints(otherGame, 7);
        storeTotal("idle", 6, 5);

        enter(2, 1);

        assertThat(pointsOf(otherGame)).isEqualTo(7);
        assertThat(totals().get("idle").total()).isEqualTo(6);
    }

    @Test
    @DisplayName("should announce the rescored points after an entered and a removed result")
    void announcesRescoredPoints() {
        enter(2, 1);
        assertThat(events.stream(PointsRescored.class)).containsExactly(new PointsRescored("g1", "r1"));

        remove();
        assertThat(events.stream(PointsRescored.class))
                .containsExactly(new PointsRescored("g1", "r1"), new PointsRescored("g1", "r1"));
    }

    @Test
    @DisplayName("should store nothing when the surrounding transaction fails")
    void storesNothingOnFailure() {
        storeTotal("idle", 6, 5);
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            enter(2, 1);
            throw new IllegalStateException("failed");
        })).hasMessage("failed");

        assertThat(pointsOf(exact)).isNull();
        assertThat(totals()).isEqualTo(
                Map.of("me", new PointsTotal(0, 0), "other", new PointsTotal(0, 0), "idle", new PointsTotal(6, 5))
        );
    }
}

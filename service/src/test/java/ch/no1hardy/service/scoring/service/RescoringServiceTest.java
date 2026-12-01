package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.scoring.ScoringModuleTestBase;
import ch.no1hardy.service.scoring.persistence.UserPointsRepository;
import ch.no1hardy.service.scoring.web.PointsChangeRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.Map;

import static ch.no1hardy.service.service.UserInfos.userInfo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class RescoringServiceTest extends ScoringModuleTestBase {
    @Autowired
    private RescoringService service;
    @Autowired
    private PointsService pointsService;
    @MockitoSpyBean
    private UserPointsRepository userPointsRepository;

    private BetInfo exact;
    private BetInfo open;
    private BetInfo winner;

    @BeforeEach
    void corruptPoints() {
        exact = insertBet("me", "g1", 2, 1, 1);
        open = insertBet("me", "g2", 1, 1, 1);
        winner = insertBet("other", "g1", 1, 0, 2);
        storePoints(open, 7);
        storePoints(winner, 99);
        storeTotal("me", 123, 4);
        storeTotal("other", 10, 5);
        storeTotal("idle", 5, null);

        when(betService.getAllBets()).thenReturn(List.of(exact, open, winner));
        when(gameLookup.getResultsByGameId(any())).thenReturn(Map.of("g1", new Scoreline(2, 1)));
        when(userLookup.getAllUsers()).thenReturn(
                List.of(userInfo("other", "Otto"), userInfo("idle", "Ida"), userInfo("me", "Mia"))
        );
    }

    @Test
    @DisplayName("rescoreEverything() - should rebuild points and totals and keep the last reviewed points")
    void rebuildsPointsAndTotals() {
        service.rescoreEverything();

        assertThat(pointsOf(exact)).isEqualTo(10);
        assertThat(pointsOf(open)).isNull();
        assertThat(pointsOf(winner)).isEqualTo(10);
        assertThat(pointsService.getTotalsByUserId(List.of("me", "other", "idle"))).isEqualTo(
                Map.of("me", new PointsTotal(10, 4), "other", new PointsTotal(10, 5), "idle", new PointsTotal(0, null))
        );
    }

    @Test
    @DisplayName("rescoreEverything() - should report exactly the changed totals in the order of the users")
    void reportsChangedTotals() {
        assertThat(service.rescoreEverything())
                .containsExactly(new PointsChangeRes("idle", "Ida", 5, 0), new PointsChangeRes("me", "Mia", 123, 10));
    }

    @Test
    @DisplayName("rescoreEverything() - should report nothing on a second run")
    void reportsNothingOnSecondRun() {
        service.rescoreEverything();

        assertThat(service.rescoreEverything()).isEmpty();
    }

    @Test
    @DisplayName("rescoreEverything() - should rescore users and bets without stored points")
    void rescoresWithoutStoredPoints() {
        jdbcTemplate.update("delete from bet_points");
        jdbcTemplate.update("delete from user_points");

        assertThat(service.rescoreEverything())
                .containsExactly(new PointsChangeRes("other", "Otto", 0, 10), new PointsChangeRes("me", "Mia", 0, 10));
    }

    @Test
    @DisplayName("rescoreEverything() - should store nothing when the totals can't be stored")
    void storesNothingOnFailure() {
        doThrow(new IllegalStateException("failed")).when(userPointsRepository).saveAll(any());

        assertThatThrownBy(() -> service.rescoreEverything()).hasMessage("failed");

        assertThat(pointsOf(open)).isEqualTo(7);
        assertThat(pointsOf(winner)).isEqualTo(99);
    }
}

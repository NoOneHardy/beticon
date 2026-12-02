package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.game.PointsLookup;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.scoring.ScoringModuleTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class BetPointsLookupServiceTest extends ScoringModuleTestBase {
    private static final BetInfo BET = new BetInfo("b1", "me", "g1", new Scoreline(3, 0), 2);
    private static final BetInfo OPEN = new BetInfo("b3", "me", "g2", new Scoreline(1, 0), 1);

    @Autowired
    private PointsLookup pointsLookup;

    @Test
    @DisplayName("getPointsByBetId() - should tell the game module the breakdown of each scored bet")
    void tellsGameModule() {
        when(betService.getBetsById(List.of("b1", "b3"))).thenReturn(List.of(BET, OPEN));
        when(gameLookup.getResultsByGameId(List.of("g1", "g2"))).thenReturn(Map.of("g1", new Scoreline(1, 0)));

        assertThat(pointsLookup.getPointsByBetId(List.of("b1", "b3")))
                .isEqualTo(Map.of("b1", new BetPoints(5, 0, 2, 0, 2, 14)));
    }
}

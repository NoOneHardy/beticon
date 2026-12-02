package ch.no1hardy.service.scoring;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.game.Scoreline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class PointsBreakdownServiceTest extends ScoringModuleTestBase {
    private static final BetInfo BET = new BetInfo("b1", "me", "g1", new Scoreline(3, 0), 2);
    private static final BetInfo SAME_GAME = new BetInfo("b2", "other", "g1", new Scoreline(0, 1), 1);
    private static final BetInfo OPEN = new BetInfo("b3", "me", "g2", new Scoreline(1, 0), 1);

    @Autowired
    private PointsBreakdownService service;

    @Test
    @DisplayName("getBreakdownsByBetId() - should score each bet with the result of its game, without open games")
    void scoresBets() {
        when(gameLookup.getResultsByGameId(List.of("g1", "g2"))).thenReturn(Map.of("g1", new Scoreline(1, 0)));

        assertThat(service.getBreakdownsByBetId(List.of(BET, SAME_GAME, OPEN))).isEqualTo(
                Map.of("b1", new PointsBreakdown(5, 0, 2, 0, 2), "b2", new PointsBreakdown(0, 0, 0, 1, 1))
        );
    }

    @Test
    @DisplayName("tallyActiveBetsOf() - should count Exact Bets and Wasted Jokers per bet of the users, without open games")
    void talliesActiveBets() {
        List<BetInfo> bets = List.of(
                new BetInfo("exact", "me", "g1", new Scoreline(3, 0), 3),
                new BetInfo("wasted-double", "me", "g2", new Scoreline(0, 2), 2),
                new BetInfo("open", "me", "g3", new Scoreline(1, 1), 3),
                new BetInfo("joker-that-scored", "other", "g1", new Scoreline(0, 3), 3),
                new BetInfo("wasted-triple", "other", "g2", new Scoreline(0, 0), 3),
                new BetInfo("exact-without-joker", "other", "g2", new Scoreline(4, 1), 1)
        );
        when(betService.getActiveBetsOfUsers(any())).thenAnswer(call -> {
            Collection<String> userIds = call.getArgument(0);
            return bets.stream().filter(bet -> userIds.contains(bet.userId())).toList();
        });
        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("g1", new Scoreline(3, 0), "g2", new Scoreline(4, 1)));

        assertThat(service.tallyActiveBetsOf(List.of("me"))).isEqualTo(new ScoringTally(1, 1));
        assertThat(service.tallyActiveBetsOf(List.of("me", "other"))).isEqualTo(new ScoringTally(2, 2));
        assertThat(service.tallyActiveBetsOf(List.of())).isEqualTo(new ScoringTally(0, 0));
    }
}

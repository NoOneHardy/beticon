package ch.no1hardy.service.dashboard.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.dashboard.web.DashboardData;
import ch.no1hardy.service.dashboard.web.GlobalStatistics;
import ch.no1hardy.service.dashboard.web.HomeRes;
import ch.no1hardy.service.dashboard.web.Statistics;
import ch.no1hardy.service.dashboard.web.UserSummary;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.scoring.ScoringTally;
import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
class DashboardServiceTest {
    private static final RankingRes ABOVE = new RankingRes("other", "other", null, 40, 1, 1);
    private static final RankingRes MINE = new RankingRes("me", "me", null, 30, 2, 2);
    private static final BetGameRes UPCOMING = new BetGameRes("g1", null, null, null, null, null, null, null);
    private static final BetGameRes RECENT = new BetGameRes("g2", null, null, null, null, null, null, null);

    @Autowired
    private DashboardService service;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserLookup userLookup;

    @MockitoBean
    private GameService gameService;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private LeaderboardService leaderboardService;

    @MockitoBean
    private BetService betService;

    @MockitoBean
    private PointsService pointsService;

    @MockitoBean
    private PointsBreakdownService pointsBreakdownService;

    @BeforeEach
    void tallyNothing() {
        when(pointsBreakdownService.tallyActiveBetsOf(any())).thenReturn(new ScoringTally(0, 0));
    }

    private UserInfo logIn(boolean isApproved, boolean isDenied) {
        UserInfo me = new UserInfo("me", "me", Optional.empty(), isApproved, isApproved, isDenied);
        SecurityHelper.mockUserLogin(authService, "me");
        when(userLookup.findUser("me")).thenReturn(Optional.of(me));
        return me;
    }

    @Test
    @DisplayName("getDashboard() - should compose the numbers of the modules that own them")
    void composesDashboard() {
        UserInfo me = logIn(true, false);
        when(leaderboardService.getUserLeaderboard(me)).thenReturn(Arrays.asList(ABOVE, MINE, null));
        when(pointsService.getTotalsByUserId(List.of("me"))).thenReturn(Map.of("me", new PointsTotal(30, 20)));
        when(groupService.getOverallPercentage("me")).thenReturn(62.5);
        when(betService.countGoalsOfActiveBets(List.of("me"))).thenReturn(7);
        when(pointsBreakdownService.tallyActiveBetsOf(List.of("me"))).thenReturn(new ScoringTally(1, 2));
        when(userLookup.getActiveUserIds()).thenReturn(List.of("me", "other"));
        when(pointsService.getTotalsByUserId(List.of("me", "other")))
                .thenReturn(Map.of("me", new PointsTotal(30, 20), "other", new PointsTotal(40, 40)));
        when(pointsBreakdownService.tallyActiveBetsOf(List.of("me", "other"))).thenReturn(new ScoringTally(4, 3));
        when(gameService.getUpcomingGames()).thenReturn(List.of(UPCOMING));
        when(gameService.getRecentResults()).thenReturn(List.of(RECENT));

        assertThat(service.getDashboard()).isEqualTo(
                new DashboardData(
                        Arrays.asList(ABOVE, MINE, null),
                        new UserSummary(30, 2, 62.5, true),
                        new Statistics(7, 1, 2),
                        new GlobalStatistics(70, 4, 3),
                        List.of(UPCOMING),
                        List.of(RECENT)
                )
        );
    }

    @Test
    @DisplayName("getDashboard() - should leave out the Ranking of a user who isn't on the Leaderboard")
    void leavesOutMissingRanking() {
        UserInfo me = logIn(false, false);
        when(leaderboardService.getUserLeaderboard(me)).thenReturn(List.of());

        assertThat(service.getDashboard().userSummary().ranking()).isNull();
    }

    @Test
    @DisplayName("getDashboard() - should show whether the Application is approved, denied or not reviewed")
    void showsReview() {
        logIn(true, false);
        assertThat(service.getDashboard().userSummary().isConfirmed()).isTrue();

        logIn(false, true);
        assertThat(service.getDashboard().userSummary().isConfirmed()).isFalse();

        logIn(false, false);
        assertThat(service.getDashboard().userSummary().isConfirmed()).isNull();
    }

    @Test
    @DisplayName("getDashboard() - should need a logged-in user who exists")
    void needsLogin() {
        SecurityHelper.mockNoLogin(authService);
        assertThatThrownBy(() -> service.getDashboard()).isInstanceOf(NotLoggedInException.class);

        SecurityHelper.mockUserLogin(authService, "unknown");
        assertThatThrownBy(() -> service.getDashboard()).isInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("getHomeData() - should give the Jackpot as the participation fee times the confirmed players")
    void composesHomeData() {
        UserInfo player = new UserInfo("p", "p", Optional.empty(), true, true, false);
        when(userLookup.getConfirmedUsers()).thenReturn(List.of(player, player, player));
        when(gameService.countActiveGames()).thenReturn(12);

        assertThat(service.getHomeData()).isEqualTo(new HomeRes(30, 3, 12));
    }
}

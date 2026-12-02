package ch.no1hardy.service.dashboard.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.dashboard.web.DashboardData;
import ch.no1hardy.service.dashboard.web.GlobalStatistics;
import ch.no1hardy.service.dashboard.web.HomeRes;
import ch.no1hardy.service.dashboard.web.Statistics;
import ch.no1hardy.service.dashboard.web.UserSummary;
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
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {
    @Value("${beticon.participation.fee}")
    private Integer participationFee;

    private final AuthService authService;
    private final UserLookup userLookup;
    private final GameService gameService;
    private final GroupService groupService;
    private final LeaderboardService leaderboardService;
    private final BetService betService;
    private final PointsService pointsService;
    private final PointsBreakdownService pointsBreakdownService;

    public DashboardData getDashboard() throws NotLoggedInException {
        UserInfo user = getLoggedInUser();
        List<RankingRes> userLeaderboard = leaderboardService.getUserLeaderboard(user);
        return new DashboardData(
                userLeaderboard,
                getUserSummary(user, userLeaderboard),
                getStatistics(user.id()),
                getGlobalStatistics(),
                gameService.getUpcomingGames(),
                gameService.getRecentResults()
        );
    }

    private UserSummary getUserSummary(UserInfo user, List<RankingRes> userLeaderboard) {
        Boolean isConfirmed;
        if (user.isApproved()) isConfirmed = true;
        else if (user.isDenied()) isConfirmed = false;
        else isConfirmed = null;

        return new UserSummary(
                sumTotals(List.of(user.id())),
                userLeaderboard.size() == 3 ? userLeaderboard.get(1).ranking() : null,
                groupService.getOverallPercentage(user.id()),
                isConfirmed
        );
    }

    private Statistics getStatistics(String userId) {
        List<String> userIds = List.of(userId);
        ScoringTally tally = pointsBreakdownService.tallyActiveBetsOf(userIds);
        return new Statistics(betService.countGoalsOfActiveBets(userIds), tally.exactBets(), tally.wastedJokers());
    }

    private GlobalStatistics getGlobalStatistics() {
        List<String> userIds = userLookup.getActiveUserIds();
        ScoringTally tally = pointsBreakdownService.tallyActiveBetsOf(userIds);
        return new GlobalStatistics(sumTotals(userIds), tally.exactBets(), tally.wastedJokers());
    }

    private int sumTotals(List<String> userIds) {
        return pointsService.getTotalsByUserId(userIds).values().stream().mapToInt(PointsTotal::total).sum();
    }

    private UserInfo getLoggedInUser() {
        return authService.getLoggedInUserId()
                .flatMap(userLookup::findUser)
                .orElseThrow(NotLoggedInException::new);
    }

    public HomeRes getHomeData() {
        int players = userLookup.getConfirmedUsers().size();
        return new HomeRes(players * participationFee, players, gameService.countActiveGames());
    }
}

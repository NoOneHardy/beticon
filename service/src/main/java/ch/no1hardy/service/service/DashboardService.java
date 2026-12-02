package ch.no1hardy.service.service;

import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import ch.no1hardy.service.bet.BetService;

import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.dashboard.DashboardData;
import ch.no1hardy.service.front.dashboard.GlobalStatistics;
import ch.no1hardy.service.front.dashboard.Statistics;
import ch.no1hardy.service.front.dashboard.UserSummary;
import ch.no1hardy.service.front.home.HomeRes;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.scoring.PointsBreakdown;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.auth.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class DashboardService {
    @Value("${beticon.participation.fee}")
    private Integer participationFee;

    private final AuthService authService;
    private final UserLookup userLookup;
    private final GameService gameService;
    private final LeaderboardService leaderboardService;
    private final GroupService groupService;
    private final BetService betService;
    private final PointsService pointsService;
    private final PointsBreakdownService pointsBreakdownService;

    /**
     * Retrieves the dashboard data for the logged-in user.
     * @return a DashboardData object containing various statistics and summaries
     * @throws NotLoggedInException if the user is not logged in
     */
    public DashboardData getDashboard() throws NotLoggedInException {
        return new DashboardData(
                leaderboardService.getUserLeaderboard(),
                getUserSummary(),
                getStatistics(),
                getGlobalStatistics(),
                gameService.getUpcomingGames(),
                gameService.getRecentResults()
        );
    }

    public GlobalStatistics getGlobalStatistics() {
        List<String> userIds = userLookup.getActiveUserIds();
        Collection<PointsBreakdown> breakdowns = getBreakdowns(betService.getActiveBetsOfUsers(userIds));
        return new GlobalStatistics(
                pointsService.getTotalsByUserId(userIds).values().stream().mapToInt(PointsTotal::total).sum(),
                count(breakdowns, PointsBreakdown::isExact),
                count(breakdowns, PointsBreakdown::isWastedJoker)
        );
    }

    public UserSummary getUserSummary() throws NotLoggedInException {
        UserInfo user = getLoggedInUser();

        Boolean isConfirmed;
        if (user.isApproved()) isConfirmed = true;
        else if (user.isDenied()) isConfirmed = false;
        else isConfirmed = null;

        List<RankingRes> userLeaderboard = leaderboardService.getUserLeaderboard(user);
        return new UserSummary(
                pointsService.getTotalsByUserId(List.of(user.id())).get(user.id()).total(),
                userLeaderboard.size() == 3 ? userLeaderboard.get(1).ranking() : null,
                groupService.getOverallPercentage(user.id()),
                isConfirmed
        );
    }

    public Statistics getStatistics() throws NotLoggedInException {
        return getStatistics(getLoggedInUser().id());
    }

    public Statistics getStatistics(String userId) {
        List<BetInfo> bets = getActiveBets(userId);
        Collection<PointsBreakdown> breakdowns = getBreakdowns(bets);
        return new Statistics(
                countGoals(bets),
                count(breakdowns, PointsBreakdown::isExact),
                count(breakdowns, PointsBreakdown::isWastedJoker)
        );
    }

    public int getTotalGoalsBet(String userId) {
        return countGoals(getActiveBets(userId));
    }

    public int getExactBets(String userId) {
        return count(getBreakdowns(getActiveBets(userId)), PointsBreakdown::isExact);
    }

    public int getWastedJokers(String userId) {
        return count(getBreakdowns(getActiveBets(userId)), PointsBreakdown::isWastedJoker);
    }

    private int countGoals(List<BetInfo> bets) {
        return bets.stream().mapToInt(bet -> bet.scoreline().total()).sum();
    }

    private Collection<PointsBreakdown> getBreakdowns(List<BetInfo> bets) {
        return pointsBreakdownService.getBreakdownsByBetId(bets).values();
    }

    private List<BetInfo> getActiveBets(String userId) {
        return betService.getActiveBetsOfUsers(List.of(userId));
    }

    private UserInfo getLoggedInUser() {
        return authService.getLoggedInUserId()
                .flatMap(userLookup::findUser)
                .orElseThrow(NotLoggedInException::new);
    }

    private int count(Collection<PointsBreakdown> breakdowns, Predicate<PointsBreakdown> condition) {
        return (int) breakdowns.stream().filter(condition).count();
    }

    /**
     * Get a record of the data that is displayed on the home screen:
     * - jackpot - how much money is in the jackpot
     * - participants - how many players are playing in total
     * - games - how many games are online
     *
     * @return the necessary data for the home screen as record
     */
    public HomeRes getHomeData() {
        return new HomeRes(
                getJackpot(),
                getParticipantsCount(),
                getGamesCount()
        );
    }

    /**
     * Calculate how much money is in the jackpot.
     * The jackpot is the product of the participation fee and the number of approved players.
     * @return an integer representing the amount of money in the jackpot
     */
    public int getJackpot() {
        return getParticipantsCount() * this.participationFee;
    }

    public int getParticipantsCount() {
        return userLookup.getConfirmedUsers().size();
    }

    /**
     * How many games are online.
     * @return an integer representing the amount of confirmed players.
     */
    public int getGamesCount() {
        return gameService.countActiveGames();
    }
}

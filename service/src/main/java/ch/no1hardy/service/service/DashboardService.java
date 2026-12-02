package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.BetService;

import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.dashboard.DashboardData;
import ch.no1hardy.service.front.dashboard.GlobalStatistics;
import ch.no1hardy.service.front.dashboard.Statistics;
import ch.no1hardy.service.front.dashboard.UserSummary;
import ch.no1hardy.service.front.home.HomeRes;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.scoring.PointsBreakdown;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class DashboardService {
    @Value("${beticon.participation.fee}")
    private Integer participationFee;

    private final CurrentUserService currentUserService;
    private final UserService userService;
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
        List<User> users = userService.listRaw();
        Collection<PointsBreakdown> breakdowns = getBreakdowns(getActiveBets(users));
        return new GlobalStatistics(
                getPoints(users).values().stream().mapToInt(PointsTotal::total).sum(),
                count(breakdowns, PointsBreakdown::isExact),
                count(breakdowns, PointsBreakdown::isWastedJoker)
        );
    }

    /**
     * Retrieves a summary of the logged-in user's dashboard.
     * @return a UserSummary object containing the user's points, percentage of games bet, confirmation status, and ranking
     * @throws NotLoggedInException if the user is not logged in
     * */
    public UserSummary getUserSummary() throws NotLoggedInException {
        User user = currentUserService.getLoggedInUser().orElseThrow(NotLoggedInException::new);

        Boolean isConfirmed;
        if (user.getUserApplicationStatus() == UserApplicationStatus.ACCEPTED
                && user.getApplicationReviewedAt() != null) isConfirmed = true;
        else if (user.getUserApplicationStatus() == UserApplicationStatus.DENIED
                && user.getApplicationReviewedAt() != null) isConfirmed = false;
        else isConfirmed = null;

        List<RankingRes> userLeaderboard = leaderboardService.getUserLeaderboard(user);
        return new UserSummary(
                getPoints(List.of(user)).get(user.getId()).total(),
                userLeaderboard.size() == 3 ? userLeaderboard.get(1).ranking() : null,
                groupService.getOverallPercentage(user.getId()),
                isConfirmed
        );
    }

    /**
     * Calculates statistics for the logged-in user.
     * @return statistics for the logged-in user
     * @throws NotLoggedInException if the user is not logged in
     */
    public Statistics getStatistics() throws NotLoggedInException {
        User user = currentUserService.getLoggedInUser().orElseThrow(NotLoggedInException::new);
        return getStatistics(user);
    }

    public Statistics getStatistics(User user) {
        List<BetInfo> bets = getActiveBets(List.of(user));
        Collection<PointsBreakdown> breakdowns = getBreakdowns(bets);
        return new Statistics(
                countGoals(bets),
                count(breakdowns, PointsBreakdown::isExact),
                count(breakdowns, PointsBreakdown::isWastedJoker)
        );
    }

    public int getTotalGoalsBet(User user) {
        return countGoals(getActiveBets(List.of(user)));
    }

    public int getExactBets(User user) {
        return count(getBreakdowns(getActiveBets(List.of(user))), PointsBreakdown::isExact);
    }

    public int getWastedJokers(User user) {
        return count(getBreakdowns(getActiveBets(List.of(user))), PointsBreakdown::isWastedJoker);
    }

    private Map<String, PointsTotal> getPoints(List<User> users) {
        return pointsService.getTotalsByUserId(users.stream().map(User::getId).toList());
    }

    private int countGoals(List<BetInfo> bets) {
        return bets.stream().mapToInt(bet -> bet.scoreline().total()).sum();
    }

    private Collection<PointsBreakdown> getBreakdowns(List<BetInfo> bets) {
        return pointsBreakdownService.getBreakdownsByBetId(bets).values();
    }

    private List<BetInfo> getActiveBets(List<User> users) {
        return betService.getActiveBetsOfUsers(users.stream().map(User::getId).toList());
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

    /**
     * How many players are confirmed.
     * @return an integer representing the amonut of confirmed players.
     */
    public int getParticipantsCount() {
        return userService.listConfirmedRaw().size();
    }

    /**
     * How many games are online.
     * @return an integer representing the amount of confirmed players.
     */
    public int getGamesCount() {
        return gameService.countActiveGames();
    }
}

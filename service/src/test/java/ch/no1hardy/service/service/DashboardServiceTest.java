package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.BetService;

import ch.no1hardy.service.bet.BetInfo;
import java.util.ArrayList;
import java.util.Collection;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import org.junit.jupiter.api.BeforeEach;

import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.dashboard.GlobalStatistics;
import ch.no1hardy.service.front.dashboard.Statistics;
import ch.no1hardy.service.front.home.HomeRes;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.model.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
public class DashboardServiceTest {
    @Autowired
    private DashboardService service;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PointsService pointsService;

    @MockitoBean
    private BetService betService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private GameService gameService;

    @MockitoBean
    private GameLookup gameLookup;

    private final List<BetInfo> bets = new ArrayList<>();

    @BeforeEach
    void beforeEach() {
        when(betService.getActiveBetsOfUsers(any())).thenAnswer(call -> {
            Collection<String> userIds = call.getArgument(0);
            return bets.stream().filter(bet -> userIds.contains(bet.userId())).toList();
        });
    }

    private User createUser(String id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private void placeBet(String id, User user, String gameId, int guestScore, int homeScore) {
        placeBet(id, user, gameId, guestScore, homeScore, 1);
    }

    private void placeBet(String id, User user, String gameId, int guestScore, int homeScore, int joker) {
        bets.add(new BetInfo(id, user.getId(), gameId, new Scoreline(homeScore, guestScore), joker));
    }

    @Test
    @DisplayName("getGlobalStatistics() - should return zero statistics if no users exist")
    void shouldReturnZeroStatisticsIfNoUsersExist() {
        when(userService.listRaw()).thenReturn(List.of());

        GlobalStatistics globalStats = service.getGlobalStatistics();

        assertEquals(0, globalStats.totalPoints());
        assertEquals(0, globalStats.exactBets());
        assertEquals(0, globalStats.wastedJokers());
    }

    @Test
    @DisplayName("getUserSummary() - should throw NotLoggedInException if no user is found")
    void shouldThrowNotLoggedInExceptionIfNoUserIsFound() {
        SecurityHelper.mockNoLogin(authService);
        assertThrows(NotLoggedInException.class, service::getUserSummary);
    }

    @Test
    @DisplayName("getStatistics() - should throw NotLoggedInException if no user is logged in")
    void shouldThrowNotLoggedInExceptionIfNoUserLoggedInForStatistics() {
        SecurityHelper.mockNoLogin(authService);
        assertThrows(NotLoggedInException.class, service::getStatistics);
    }

    @Test
    @DisplayName("getStatistics(User) - should return correct statistics for a user with active bets")
    void shouldReturnCorrectStatisticsForUserWithActiveBets() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1, 2);

        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("game-1", new Scoreline(3, 2), "game-2", new Scoreline(4, 0)));

        Statistics stats = service.getStatistics(user);

        assertEquals(7, stats.totalGoalsBet());
        assertEquals(1, stats.exactBets());
        assertEquals(1, stats.wastedJokers());
    }

    @Test
    @DisplayName("getStatistics(User) - should return zero statistics for a user with no active bets")
    void shouldReturnZeroStatisticsForUserWithNoActiveBets() {
        User user = createUser("user-1");

        Statistics stats = service.getStatistics(user);

        assertEquals(0, stats.totalGoalsBet());
        assertEquals(0, stats.exactBets());
        assertEquals(0, stats.wastedJokers());
    }

    @Test
    @DisplayName("getStatistics(User) - should handle games without result gracefully")
    void shouldHandleGamesWithoutResultGracefully() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        Statistics stats = service.getStatistics(user);

        assertEquals(7, stats.totalGoalsBet());
        assertEquals(0, stats.exactBets());
        assertEquals(0, stats.wastedJokers());
    }

    @Test
    @DisplayName("getTotalGoalsBet(User) - should return total goals for active bets")
    void shouldReturnTotalGoalsForActiveBets() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        int totalGoals = service.getTotalGoalsBet(user);

        assertEquals(7, totalGoals);
    }

    @Test
    @DisplayName("getTotalGoalsBet(User) - should return zero if user has no bets")
    void shouldReturnZeroIfUserHasNoBetsInGetTotalGoalsBet() {
        User user = createUser("user-1");

        int totalGoals = service.getTotalGoalsBet(user);

        assertEquals(0, totalGoals);
    }

    @Test
    @DisplayName("getExactBets(User) - should count active bets with exact score matches")
    void shouldReturnCorrectCountForActiveBetsWithExactScoreMatches() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("game-1", new Scoreline(3, 2), "game-2", new Scoreline(1, 1)));

        int exactBets = service.getExactBets(user);

        assertEquals(2, exactBets);
    }

    @Test
    @DisplayName("getExactBets(User) - should return zero if no bets match exact scores")
    void shouldReturnZeroIfNoBetsMatchExactScores() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("game-1", new Scoreline(3, 0), "game-2", new Scoreline(2, 2)));

        int exactBets = service.getExactBets(user);

        assertEquals(0, exactBets);
    }

    @Test
    @DisplayName("getExactBets(User) - should return zero if user has no active bets")
    void shouldReturnZeroIfUserHasNoActiveBets() {
        User user = createUser("user-1");

        int exactBets = service.getExactBets(user);

        assertEquals(0, exactBets);
    }

    @Test
    @DisplayName("getExactBets(User) - should handle null game results gracefully")
    void shouldHandleNullGameResultsGracefully() {
        User user = createUser("user-1");
        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        int exactBets = service.getExactBets(user);

        assertEquals(0, exactBets);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should return zero if user has no bets")
    void shouldReturnZeroIfUserHasNoBetsInWastedJokers() {
        User user = createUser("user-1");

        int wastedJokers = service.getWastedJokers(user);

        assertEquals(0, wastedJokers);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should return zero if no jokers are used")
    void shouldReturnZeroIfNoJokersUsed() {
        User user = createUser("user-1");
        placeBet("bet-1", user, "game-1", 2, 3);
        placeBet("bet-2", user, "game-2", 1, 1);

        int wastedJokers = service.getWastedJokers(user);

        assertEquals(0, wastedJokers);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should return correct count for bets with wasted jokers")
    void shouldReturnCorrectCountForBetsWithWastedJokers() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3, 2);
        placeBet("bet-2", user, "game-2", 1, 1, 3);

        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("game-1", new Scoreline(0, 4), "game-2", new Scoreline(3, 0)));

        int wastedJokers = service.getWastedJokers(user);

        assertEquals(2, wastedJokers);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should count a wasted triple joker as 1 wasted joker")
    void shouldCountTripleJokerAs1WastedJoker() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3, 3);
        when(gameLookup.getResultsByGameId(any())).thenReturn(Map.of("game-1", new Scoreline(0, 4)));

        int wastedJokers = service.getWastedJokers(user);

        assertEquals(1, wastedJokers);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should count a wasted double joker as 1 wasted joker")
    void shouldCountDoubleJokerAs1WastedJokers() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3, 2);
        when(gameLookup.getResultsByGameId(any())).thenReturn(Map.of("game-1", new Scoreline(0, 4)));

        int wastedJokers = service.getWastedJokers(user);

        assertEquals(1, wastedJokers);
    }

    @Test
    @DisplayName("getWastedJokers(User) - should not count jokers on bets that earned points")
    void shouldNotCountJokersOnBetsThatEarnedPoints() {
        User user = createUser("user-1");

        placeBet("bet-1", user, "game-1", 2, 3, 2);
        placeBet("bet-2", user, "game-2", 1, 3, 3);
        placeBet("bet-3", user, "game-3", 0, 3, 2);
        when(gameLookup.getResultsByGameId(any())).thenReturn(
                Map.of("game-1", new Scoreline(3, 2), "game-2", new Scoreline(1, 0), "game-3", new Scoreline(0, 3))
        );

        assertEquals(0, service.getWastedJokers(user));
    }

    @Test
    @DisplayName("getGlobalStatistics() - should count exact bets and wasted jokers per bet across users")
    void shouldCountExactBetsAndWastedJokersPerBetGlobally() {
        User user1 = createUser("user-1");
        User user2 = createUser("user-2");

        placeBet("bet-1", user1, "game-1", 4, 0, 3);
        placeBet("bet-2", user2, "game-1", 0, 3, 1);
        placeBet("bet-3", user2, "game-2", 0, 1, 2);
        when(gameLookup.getResultsByGameId(any()))
                .thenReturn(Map.of("game-1", new Scoreline(3, 0), "game-2", new Scoreline(0, 4)));

        when(userService.listRaw()).thenReturn(List.of(user1, user2));
        when(pointsService.getTotalsByUserId(List.of("user-1", "user-2")))
                .thenReturn(Map.of("user-1", new PointsTotal(10, 0), "user-2", new PointsTotal(5, 0)));

        GlobalStatistics stats = service.getGlobalStatistics();

        assertEquals(15, stats.totalPoints());
        assertEquals(1, stats.exactBets());
        assertEquals(2, stats.wastedJokers());
    }

    @Test
    @DisplayName("participationFee - should load from application properties")
    void participationFee01() throws Exception {
        var field = DashboardService.class.getDeclaredField("participationFee");
        field.setAccessible(true);
        Object value = field.get(service);

        assertEquals(10, value);
    }

    @Test
    @DisplayName("getGamesCount() - should count how many games are online")
    void getGamesCount01() {
        when(gameService.countActiveGames()).thenReturn(3);
        assertEquals(3, service.getGamesCount());
    }

    @Test
    @DisplayName("getGamesCount() - should return null if there are no games")
    void getGamesCount02() {
        when(gameService.countActiveGames()).thenReturn(0);
        assertEquals(0, service.getGamesCount());
    }

    @Test
    @DisplayName("getParticipantsCount() - should return number of approved players")
    void getParticipantsCount01() {
        when(userService.listConfirmedRaw()).thenReturn(List.of(new User(), new User(), new User()));
        assertEquals(3, service.getParticipantsCount());
    }

    @Test
    @DisplayName("getParticipantsCount() - should return 0 if no players where found")
    void getParticipantsCount02() {
        when(userService.listConfirmedRaw()).thenReturn(List.of());
        assertEquals(0, service.getParticipantsCount());
    }

    @Test
    @DisplayName("getJackpot() - should calculate using particpants count and participation fee")
    void getJackpot01() {
        when(userService.listConfirmedRaw()).thenReturn(List.of(new User(), new User()));
        assertEquals(2, service.getParticipantsCount());
        assertEquals(20, service.getJackpot());
    }

    @Test
    @DisplayName("getHomeData() - should bundle data for home screen as HomeRes record")
    void getHomeData01() {
        when(userService.listConfirmedRaw()).thenReturn(List.of(new User(), new User()));
        when(gameService.countActiveGames()).thenReturn(1);

        assertEquals(new HomeRes(20, 2, 1), service.getHomeData());
    }
}

package ch.no1hardy.service;

import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.team.TeamService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.service.RescoringService;
import ch.no1hardy.service.scoring.web.PointsChangeRes;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.bet.service.BetPlacementService;
import ch.no1hardy.service.bet.web.BetReq;
import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.bet.persistence.BetRepository;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.Group;
import ch.no1hardy.service.game.persistence.GroupRepository;
import ch.no1hardy.service.team.TeamHelper;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
public class ResultToPointsFlowTest {
    @Autowired
    private GameService service;
    @Autowired
    private BetPlacementService betPlacementService;
    @MockitoSpyBean
    private RescoringService rescoringService;
    @Autowired
    private PointsService pointsService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private BetRepository betRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TeamService teamService;
    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TransactionTemplate transaction;

    @MockitoBean
    private AuthService authService;

    private Game game;
    private User exactUser;
    private User winnerUser;
    private User missUser;
    private Bet exactBet;
    private Bet winnerBet;
    private Bet missBet;

    @BeforeEach
    void beforeEach() {
        Group group = new Group();
        group.setName("Group " + UUID.randomUUID());
        group = groupRepository.save(group);

        game = new Game();
        game.setGroup(group);
        game.setTimestamp(LocalDateTime.now().minusDays(1));
        game.setTeamHomeId(TeamHelper.createTeam(teamService));
        game.setTeamGuestId(TeamHelper.createTeam(teamService));
        game = gameRepository.save(game);

        exactUser = createUser();
        winnerUser = createUser();
        missUser = createUser();

        exactBet = createBet(exactUser, 2, 1, 1);
        winnerBet = createBet(winnerUser, 1, 0, 2);
        missBet = createBet(missUser, 0, 0, 1);

        SecurityHelper.mockUserLogin(authService, exactUser.getId());
    }

    @AfterEach
    void afterEach() {
        jdbcTemplate.update("update game set result_id = null");
        List.of(
                "notification", "preference", "verification_code", "bet_points", "user_points", "bet", "score",
                "game", "`beticon-group`", "team", "`beticon-user`"
        ).forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private User createUser() {
        String name = "user-" + UUID.randomUUID();
        User user = new User();
        user.setUsername(name);
        user.setPassword("password");
        user.setEmail(name + "@example.com");
        user.setFirstname("First");
        user.setLastname("Last");
        user.setEmailVerifiedAt(LocalDateTime.now());
        user.approve();
        return userRepository.save(user);
    }

    private Bet createBet(User user, int home, int guest, int joker) {
        Bet bet = new Bet();
        bet.setUserId(user.getId());
        bet.setGameId(game.getId());
        bet.setScoreline(new Scoreline(home, guest));
        bet.setJoker(joker);
        return betRepository.save(bet);
    }

    private void enterResult(Integer home, Integer guest) {
        enterResult(game, home, guest);
    }

    private void enterResult(Game target, Integer home, Integer guest) {
        ResultReq req = new ResultReq(null, home, guest);
        service.uploadResult(target.getId(), req);
    }

    private Game createOtherGame() {
        Game other = new Game();
        other.setGroup(game.getGroup());
        other.setTimestamp(LocalDateTime.now().minusDays(2));
        other.setTeamHomeId(game.getTeamHomeId());
        other.setTeamGuestId(game.getTeamGuestId());
        return gameRepository.save(other);
    }

    private Integer storedPoints(Bet bet) {
        return jdbcTemplate.query(
                "select points from bet_points where bet_id = ?",
                rows -> rows.next() ? (Integer) rows.getObject(1) : null,
                bet.getId()
        );
    }

    private Integer total(User user) {
        return pointsService.getTotalsByUserId(List.of(user.getId())).get(user.getId()).total();
    }

    private Integer lastReviewed(User user) {
        return pointsService.getTotalsByUserId(List.of(user.getId())).get(user.getId()).lastReviewed();
    }

    private void scoreExactUserOnOtherGame() {
        Game other = createOtherGame();
        Bet otherBet = new Bet();
        otherBet.setUserId(exactUser.getId());
        otherBet.setGameId(other.getId());
        otherBet.setScoreline(new Scoreline(3, 0));
        otherBet.setJoker(1);
        betRepository.save(otherBet);
        enterResult(other, 3, 0);
    }

    @Test
    @DisplayName("uploadResult() - should store each Bet's Points and set each total to the sum of their Bets")
    void shouldStorePointsAndSetTotalsOnEntry() {
        enterResult(2, 1);

        assertEquals(10, storedPoints(exactBet));
        assertEquals(10, storedPoints(winnerBet)); // winner (5) with a x2 Joker
        assertEquals(0, storedPoints(missBet));
        assertEquals(10, total(exactUser));
        assertEquals(10, total(winnerUser));
        assertEquals(0, total(missUser));
    }

    @Test
    @DisplayName("uploadResult() - should sum a user's total over all of their Bets")
    void shouldSumTotalOverAllBetsOfAUser() {
        Game other = createOtherGame();

        Bet otherBet = new Bet();
        otherBet.setUserId(exactUser.getId());
        otherBet.setGameId(other.getId());
        otherBet.setScoreline(new Scoreline(1, 1));
        otherBet.setJoker(1);
        betRepository.save(otherBet);

        ResultReq otherResult = new ResultReq(null, 1, 1);
        service.uploadResult(other.getId(), otherResult);
        enterResult(2, 1);

        assertEquals(20, total(exactUser));
    }

    @Test
    @DisplayName("uploadResult() - should replace the Points when the Result is corrected, without double counting")
    void shouldReplacePointsOnCorrection() {
        enterResult(2, 1);
        enterResult(1, 0);

        assertEquals(5, storedPoints(exactBet)); // winner only
        assertEquals(20, storedPoints(winnerBet)); // exact 1-0 is 10 Points, x2 Joker
        assertEquals(2, storedPoints(missBet)); // 0-0 still has the guest goals right
        assertEquals(5, total(exactUser));
        assertEquals(20, total(winnerUser));
        assertEquals(2, total(missUser));

        enterResult(1, 0);
        assertEquals(5, total(exactUser));
    }

    @Test
    @DisplayName("uploadResult() - should clear the Points and lower the totals when the Result is removed")
    void shouldClearPointsOnRemoval() {
        enterResult(2, 1);
        enterResult(null, null);

        assertNull(storedPoints(exactBet));
        assertNull(storedPoints(winnerBet));
        assertNull(storedPoints(missBet));
        assertEquals(0, total(exactUser));
        assertEquals(0, total(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should clear every Bet's Points when the Game's first Bet was updated after the Result was created")
    void shouldScoreEveryBetWhenABetWasUpdatedAfterTheResult() {
        enterResult(2, 1);

        Bet lateBet = firstBetOfGame();
        LocalDateTime resultCreatedAt = transaction
                .execute(status -> gameRepository.findById(game.getId()).orElseThrow().getResult().getCreatedAt());
        jdbcTemplate
                .update("update bet set updated_at = ? where id = ?", resultCreatedAt.plusMinutes(1), lateBet.getId());
        assertTrue(betRepository.findById(lateBet.getId()).orElseThrow().getUpdatedAt().isAfter(resultCreatedAt));
        assertEquals(lateBet.getId(), firstBetOfGame().getId());

        enterResult(null, null);

        assertNull(storedPoints(exactBet));
        assertNull(storedPoints(winnerBet));
        assertNull(storedPoints(missBet));
        assertEquals(0, total(exactUser));
        assertEquals(0, total(winnerUser));
        assertEquals(0, total(missUser));
    }

    private Bet firstBetOfGame() {
        return transaction.execute(status -> betRepository.findAllByGameId(game.getId()).getFirst());
    }

    @Test
    @DisplayName("uploadResult() - should leave the last reviewed Points alone for a blank row on a Game without Result")
    void shouldKeepLastReviewedPointsOnBlankRowWithoutResult() {
        scoreExactUserOnOtherGame(); // total 10, last reviewed 0

        enterResult(null, null);

        assertEquals(0, lastReviewed(exactUser));
        assertEquals(10, total(exactUser));
    }

    @Test
    @DisplayName("uploadResult() - should remember the totals before a new Result as the last reviewed Points")
    void shouldSetLastReviewedPointsToTotalsBeforeEntry() {
        scoreExactUserOnOtherGame();

        enterResult(2, 1);

        assertEquals(10, lastReviewed(exactUser));
        assertEquals(20, total(exactUser));
        assertEquals(0, lastReviewed(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should remember the totals before the removal as the last reviewed Points")
    void shouldSetLastReviewedPointsToTotalsBeforeRemoval() {
        scoreExactUserOnOtherGame();
        enterResult(2, 1);

        enterResult(null, null);

        assertEquals(20, lastReviewed(exactUser));
        assertEquals(10, total(exactUser));
        assertEquals(10, lastReviewed(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should remember the totals without the old Result as the last reviewed Points on a correction")
    void shouldSetLastReviewedPointsToTotalsWithoutOldResultOnCorrection() {
        scoreExactUserOnOtherGame();
        enterResult(2, 1); // exact bettor 20, winner bettor 10

        enterResult(1, 0); // exact bettor 15, winner bettor 20

        assertEquals(10, lastReviewed(exactUser));
        assertEquals(15, total(exactUser));
        assertEquals(0, lastReviewed(winnerUser));
        assertEquals(20, total(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should leave the previous Result, Points and totals intact when a correction fails halfway")
    void shouldRollBackEverythingWhenACorrectionFailsHalfway() {
        scoreExactUserOnOtherGame();
        enterResult(2, 1);
        Integer reviewedBefore = lastReviewed(exactUser);

        List<String> notificationsBefore = notificationIds();

        doAnswer(call -> {
            call.callRealMethod();
            throw new IllegalStateException("last step failed");
        }).when(rescoringService).rescoreCorrectedGame(game.getId());

        assertThrows(IllegalStateException.class, () -> enterResult(1, 0));

        Score result = transaction.execute(status -> gameRepository.findById(game.getId()).orElseThrow().getResult());
        assertEquals(2, result.getScoreTeamHome());
        assertEquals(1, result.getScoreTeamGuest());
        assertEquals(10, storedPoints(exactBet));
        assertEquals(10, storedPoints(winnerBet));
        assertEquals(0, storedPoints(missBet));
        assertEquals(20, total(exactUser));
        assertEquals(10, total(winnerUser));
        assertEquals(0, total(missUser));
        assertEquals(reviewedBefore, lastReviewed(exactUser));
        assertThat(notificationIds()).containsExactlyInAnyOrderElementsOf(notificationsBefore);
    }

    private List<String> rankingNotificationsOf(User user) {
        return jdbcTemplate.queryForList(
                "select content from notification where user_id = ? and type = 'RANKING_UPDATE'", String.class,
                user.getId()
        );
    }

    private void clearNotifications() {
        jdbcTemplate.update("delete from notification");
    }

    @Test
    @DisplayName("uploadResult() - should tell each user who moved how far the entered Result moved them")
    void shouldNotifyRankingMovementOnEntry() {
        enterResult(2, 1);

        assertThat(rankingNotificationsOf(exactUser)).isEmpty();
        assertThat(rankingNotificationsOf(winnerUser)).isEmpty();
        assertThat(rankingNotificationsOf(missUser))
                .containsExactly("Schade, du bist in der Rangliste um 2 Plätze abgestiegen.");
    }

    private void enterResultAgo(Duration age, int home, int guest) {
        enterResult(home, guest);
        jdbcTemplate.update(
                "update score set created_at = ? where game_id = ?", LocalDateTime.now().minus(age), game.getId()
        );
    }

    @Test
    @DisplayName("uploadResult() - should measure the movement of a Result correction from the Rankings without the Result")
    void shouldNotifyCorrectionMovementFromNoResult() {
        enterResultAgo(Duration.ofMinutes(4), 2, 1);
        clearNotifications();

        enterResult(1, 0);

        assertThat(rankingNotificationsOf(exactUser))
                .containsExactly("Schade, du bist in der Rangliste um 1 Platz abgestiegen.");
        assertThat(rankingNotificationsOf(winnerUser)).isEmpty();
        assertThat(rankingNotificationsOf(missUser))
                .containsExactly("Schade, du bist in der Rangliste um 2 Plätze abgestiegen.");
    }

    @Test
    @DisplayName("uploadResult() - should measure the movement of a Result modification from the Rankings under the old Result")
    void shouldNotifyModificationMovementFromOldResult() {
        scoreExactUserOnOtherGame();
        enterResultAgo(Duration.ofMinutes(6), 2, 1); // exact bettor 20, winner bettor 10, miss bettor 0
        clearNotifications();

        enterResult(1, 0); // exact bettor 15, winner bettor 20, miss bettor 2

        assertEquals(20, lastReviewed(exactUser));
        assertEquals(10, lastReviewed(winnerUser));
        assertThat(rankingNotificationsOf(exactUser))
                .containsExactly("Schade, du bist in der Rangliste um 1 Platz abgestiegen.");
        assertThat(rankingNotificationsOf(winnerUser))
                .containsExactly("Gratuliere, du bist in der Rangliste um 1 Platz aufgestiegen.");
        assertThat(rankingNotificationsOf(missUser)).isEmpty();
    }

    @Test
    @DisplayName("uploadResult() - should keep the 5 minutes running from the first entry when a Result is replaced")
    void shouldNotRestartTheCorrectionWindow() {
        enterResultAgo(Duration.ofMinutes(4), 2, 1);
        LocalDateTime createdAt = resultCreatedAt();

        enterResult(1, 0);
        assertEquals(createdAt, resultCreatedAt());

        enterResultAgo(Duration.ofMinutes(6), 2, 1);
        createdAt = resultCreatedAt();
        enterResult(1, 0);
        assertEquals(createdAt, resultCreatedAt());
    }

    private LocalDateTime resultCreatedAt() {
        return jdbcTemplate.queryForObject(
                "select created_at from score where game_id = ?", LocalDateTime.class, game.getId()
        );
    }

    @Test
    @DisplayName("uploadResult() - should show only the corrected Game's effect when another Result was entered in between")
    void shouldMeasureCorrectionWithTheResultEnteredInBetween() {
        enterResult(2, 1);
        scoreExactUserOnOtherGame();

        enterResult(1, 0);

        assertEquals(10, lastReviewed(exactUser));
        assertEquals(15, total(exactUser));
        assertEquals(0, lastReviewed(winnerUser));
        assertEquals(20, total(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should measure the movement of a removal from the Rankings under the removed Result")
    void shouldNotifyRankingMovementOnRemoval() {
        enterResult(2, 1);
        clearNotifications();

        enterResult(null, null);

        assertThat(rankingNotificationsOf(exactUser)).isEmpty();
        assertThat(rankingNotificationsOf(winnerUser)).isEmpty();
        assertThat(rankingNotificationsOf(missUser))
                .containsExactly("Gratuliere, du bist in der Rangliste um 2 Plätze aufgestiegen.");
    }

    @Test
    @DisplayName("uploadResult() - should treat a Result entered after a removal as a first entry")
    void shouldTreatReentryAsFirstEntry() {
        enterResultAgo(Duration.ofMinutes(6), 2, 1);
        enterResult(null, null);
        clearNotifications();

        enterResult(1, 0);
        assertThat(rankingNotificationsOf(missUser))
                .containsExactly("Schade, du bist in der Rangliste um 2 Plätze abgestiegen.");

        enterResult(2, 1);
        assertEquals(0, lastReviewed(winnerUser));
    }

    @Test
    @DisplayName("uploadResult() - should change nothing when the same Result is sent again")
    void shouldIgnoreUnchangedResult() {
        enterResultAgo(Duration.ofMinutes(6), 2, 0);
        clearNotifications();
        LocalDateTime createdAt = resultCreatedAt();

        enterResult(2, 0);
        enterResult(2, null);

        assertEquals(createdAt, resultCreatedAt());
        assertEquals(0, lastReviewed(exactUser));
        assertEquals(0, jdbcTemplate.queryForObject("select count(*) from notification", Integer.class));
    }

    private List<String> notificationIds() {
        return jdbcTemplate.queryForList("select id from notification", String.class);
    }

    private int resultNotificationsOf(User user) {
        return jdbcTemplate.queryForObject(
                "select count(*) from notification where user_id = ? and type = 'NEW_RESULT'", Integer.class,
                user.getId()
        );
    }

    @Test
    @DisplayName("uploadResult() - should replace the mistaken Result's notifications on every correction, read or not")
    void shouldWithdrawNotificationsOfTheMistakenResult() {
        enterResult(0, 0);
        jdbcTemplate.update("update notification set is_read = true where user_id = ?", missUser.getId());
        List<String> mistaken = notificationIds();

        enterResult(2, 1);
        List<String> secondMistake = notificationIds();
        assertThat(secondMistake).isNotEmpty().doesNotContainAnyElementsOf(mistaken);

        enterResult(1, 0);
        assertThat(notificationIds()).isNotEmpty().doesNotContainAnyElementsOf(secondMistake);
        assertEquals(1, resultNotificationsOf(missUser));
        assertThat(rankingNotificationsOf(missUser))
                .containsExactly("Schade, du bist in der Rangliste um 2 Plätze abgestiegen.");
    }

    @Test
    @DisplayName("uploadResult() - should keep the notifications of other Games and of a removed Result on a correction")
    void shouldKeepOtherNotificationsOnCorrection() {
        scoreExactUserOnOtherGame();
        enterResult(0, 0);
        enterResult(null, null);
        List<String> kept = notificationIds();
        enterResult(2, 1);

        enterResult(1, 0);

        assertThat(notificationIds()).containsAll(kept);
        assertEquals(4, resultNotificationsOf(missUser));
    }

    @Test
    @DisplayName("uploadResult() - should keep the earlier notifications on a modification and a removal")
    void shouldKeepNotificationsOnModificationAndRemoval() {
        enterResultAgo(Duration.ofMinutes(6), 2, 1);
        List<String> ofEntry = notificationIds();

        enterResult(1, 0);
        List<String> ofModification = notificationIds();
        assertThat(ofModification).containsAll(ofEntry);

        enterResult(null, null);
        assertThat(notificationIds()).containsAll(ofModification);
        assertEquals(3, resultNotificationsOf(missUser));
    }

    @Test
    @DisplayName("uploadResult() - should leave the last reviewed Points of a deleted user alone")
    void shouldSnapshotOnlyActiveUsers() {
        scoreExactUserOnOtherGame();
        jdbcTemplate.update("update `beticon-user` set deleted_at = now() where id = ?", exactUser.getId());

        enterResult(2, 1);

        assertEquals(0, lastReviewed(exactUser));
        assertEquals(20, total(exactUser));
    }

    @Test
    @DisplayName("uploadBet() - should remove and replace a Bet that had Points before its Result was removed")
    void shouldRemoveABetThatHadPoints() {
        enterResult(2, 1);
        enterResult(null, null);
        jdbcTemplate.update(
                "update game set timestamp = ? where id = ?", LocalDateTime.now().plusDays(1), game.getId()
        );

        betPlacementService.uploadBet(game.getId(), new BetReq(null, null, null, 1));
        assertTrue(betRepository.findById(exactBet.getId()).isEmpty());

        SecurityHelper.mockUserLogin(authService, winnerUser.getId());
        betPlacementService.uploadBet(game.getId(), new BetReq(null, 2, 1, 1));
        assertTrue(betRepository.findById(winnerBet.getId()).isEmpty());

        enterResult(2, 1);
        assertEquals(0, total(exactUser));
        assertEquals(10, total(winnerUser));
    }

    @Test
    @DisplayName("getGroup() - should keep the time a Bet was last saved when its Points change")
    void shouldKeepLastSavedAtWhenPointsChange() {
        LocalDateTime savedAt = LocalDateTime.of(2026, 6, 10, 10, 0);
        jdbcTemplate.update("update bet set updated_at = ? where id = ?", savedAt, exactBet.getId());

        enterResult(2, 1);
        assertEquals(savedAt, lastSavedAt());

        enterResult(1, 0);
        enterResult(null, null);
        assertEquals(savedAt, lastSavedAt());
    }

    private LocalDateTime lastSavedAt() {
        return transaction.execute(status -> groupService.getGroup(game.getGroup().getId()).lastSavedAt());
    }

    @Test
    @DisplayName("rescoreEverything() - should rebuild corrupted Points and totals from the Bets and Results")
    void shouldRescoreEverything() {
        enterResult(2, 1);
        jdbcTemplate.update("update bet_points set points = 99 where bet_id = ?", exactBet.getId());
        jdbcTemplate.update("delete from bet_points where bet_id = ?", winnerBet.getId());
        jdbcTemplate.update("update user_points set total = 123 where user_id = ?", exactUser.getId());

        List<PointsChangeRes> changes = rescoringService.rescoreEverything();

        assertTrue(changes.contains(new PointsChangeRes(exactUser.getId(), exactUser.getUsername(), 123, 10)));
        assertTrue(changes.stream().noneMatch(change -> change.userId().equals(winnerUser.getId())));
        assertEquals(10, storedPoints(exactBet));
        assertEquals(10, storedPoints(winnerBet));
        assertEquals(10, total(exactUser));
    }

    @Test
    @DisplayName("rescoreEverything() - should credit the Points to the user the Bet belongs to now")
    void shouldCreditTheUserOfTheBet() {
        enterResult(2, 1);
        jdbcTemplate.update("update bet set user_id = ? where id = ?", missUser.getId(), exactBet.getId());

        rescoringService.rescoreEverything();

        assertEquals(0, total(exactUser));
        assertEquals(10, total(missUser));
    }
}

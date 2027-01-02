package ch.no1hardy.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.dashboard.service.DashboardService;
import ch.no1hardy.service.dashboard.web.ApplicationRes;
import ch.no1hardy.service.dashboard.web.ApplicationStatus;
import ch.no1hardy.service.dashboard.web.BeforeRes;
import ch.no1hardy.service.dashboard.web.DashboardData;
import ch.no1hardy.service.dashboard.web.HostCountsRes;
import ch.no1hardy.service.dashboard.web.PaidPlaceRes;
import ch.no1hardy.service.dashboard.web.PaymentRes;
import ch.no1hardy.service.dashboard.web.WinnerRes;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.game.TournamentPhase;
import ch.no1hardy.service.game.web.BetRes;
import ch.no1hardy.service.leaderboard.PointsGapRes;
import ch.no1hardy.service.leaderboard.StandingRes;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.scoring.ScoringStatistics;
import ch.no1hardy.service.storage.StorageService;
import ch.no1hardy.service.user.service.ApplicationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

@SpringBootTest
class DashboardFlowTest {
    private static final ZoneId ZONE = ZoneId.of("CET");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 18, 17, 46);

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private ApplicationService applicationService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private Clock clock;
    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private MailService mailService;
    @MockitoBean
    private StorageService storageService;

    @BeforeEach
    void beforeEach() {
        when(clock.getZone()).thenReturn(ZONE);
        setNow(NOW);
        insertUser("me");
        SecurityHelper.mockUserLogin(authService, "me");
        jdbcTemplate.update(
                "insert into team (id, name, short_name, flag, created_at, updated_at)" +
                        " values ('sui', 'Schweiz', 'SUI', 'f', now(), now())"
        );
        insertGroup("a", 0, false);
        insertGroup("final", 1, true);
    }

    @AfterEach
    void deleteEverything() {
        jdbcTemplate.update("update game set result_id = null");
        List.of(
                "notification", "preference", "bet_points", "user_points", "bet", "score", "game", "`beticon-group`",
                "team", "`beticon-user`"
        ).forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void setNow(LocalDateTime now) {
        when(clock.instant()).thenReturn(now.atZone(ZONE).toInstant());
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0, 0)",
                id, id + "@example.com", id
        );
    }

    private void confirm(String id, int points) {
        confirm(id, points, points);
    }

    private void confirm(String id, int points, int lastReviewed) {
        set(id, "email_verified_at = now(), application_reviewed_at = now(), user_application_status = 1");
        storeTotal(id, points, lastReviewed);
    }

    private void insertPlayer(String id, int points) {
        insertUser(id);
        confirm(id, points);
    }

    private void storeTotal(String id, int points, int lastReviewed) {
        jdbcTemplate.update(
                "insert into user_points (user_id, total, last_reviewed) values (?, ?, ?)", id, points, lastReviewed
        );
    }

    private void set(String id, String assignment) {
        jdbcTemplate.update("update `beticon-user` set " + assignment + " where id = ?", id);
    }

    private void insertGroup(String id, int order, boolean isKnockout) {
        jdbcTemplate.update(
                "insert into `beticon-group` (id, name, is_knockout, `sort-order`, created_at, updated_at)" +
                        " values (?, ?, ?, ?, now(), now())",
                id, id, isKnockout, order
        );
    }

    private void insertGame(String id, String group, LocalDateTime kickoff) {
        jdbcTemplate.update(
                "insert into game (id, group_id, team_home_id, team_guest_id, timestamp, created_at, updated_at)" +
                        " values (?, ?, 'sui', 'sui', ?, now(), now())",
                id, group, kickoff
        );
    }

    private void insertGames(String prefix, int count, LocalDateTime firstKickoff) {
        IntStream.rangeClosed(1, count).forEach(i -> insertGame(prefix + i, "a", firstKickoff.plusHours(i)));
    }

    private void enterResult(String game, int home, int guest) {
        enterResult(game, home, guest, NOW.minusHours(1), NOW.minusHours(1));
    }

    private void enterResult(String game, int home, int guest, LocalDateTime enteredAt, LocalDateTime changedAt) {
        jdbcTemplate.update(
                "insert into score (id, game_id, score_team_home, score_team_guest, created_at, updated_at)" +
                        " values (?, ?, ?, ?, ?, ?)",
                "r-" + game, game, home, guest, enteredAt, changedAt
        );
        jdbcTemplate.update("update game set result_id = ? where id = ?", "r-" + game, game);
    }

    private void insertBet(String user, String game, int home, int guest, int joker) {
        jdbcTemplate.update(
                "insert into bet (id, user_id, game_id, score_team_home, score_team_guest, joker, created_at," +
                        " updated_at) values (?, ?, ?, ?, ?, ?, now(), now())",
                user + "-" + game, user, game, home, guest, joker
        );
    }

    private DashboardData dashboard() {
        return dashboardService.getDashboard();
    }

    @Test
    @DisplayName("Tournament phase - should be Before until the first Game kicks off")
    void isBeforeUntilFirstKickoff() {
        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.BEFORE);

        insertGame("g1", "a", NOW.plusMinutes(1));
        insertGame("g2", "a", NOW.plusDays(1));
        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.BEFORE);

        setNow(NOW.plusMinutes(1));
        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.RUNNING);
    }

    @Test
    @DisplayName("Tournament phase - should stay Running in a gap, while the last Group has no Games")
    void isRunningInGap() {
        insertGame("g1", "a", NOW.minusDays(1));
        enterResult("g1", 1, 0);

        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.RUNNING);
        assertThat(dashboard().nextGames().games()).isEmpty();
    }

    @Test
    @DisplayName("Tournament phase - should be Finished once every Game has a Result and the last Group has Games")
    void isFinishedWithEveryResult() {
        insertGame("g1", "a", NOW.minusDays(2));
        insertGame("g2", "final", NOW.minusDays(1));
        enterResult("g1", 1, 0);
        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.RUNNING);

        enterResult("g2", 1, 0);
        assertThat(dashboard().phase()).isEqualTo(TournamentPhase.FINISHED);
    }

    @Test
    @DisplayName("Next Games - should show the next five by kick-off, however far away, and count the further Open Games")
    void showsNextGames() {
        insertGame("later", "a", NOW.plusDays(40));
        insertGames("g", 6, NOW.plusDays(20));
        insertGame("started", "a", NOW);
        insertBet("me", "g1", 1, 0, 1);
        insertUser("other");
        insertBet("other", "g2", 1, 0, 1);
        insertBet("other", "later", 1, 0, 1);

        assertThat(dashboard().nextGames().games()).extracting(BetGameRes::id)
                .containsExactly("g1", "g2", "g3", "g4", "g5");
        assertThat(dashboard().nextGames().games().getFirst().bet()).isNotNull();
        assertThat(dashboard().nextGames().furtherOpenGames()).isEqualTo(2);

        insertBet("me", "later", 1, 0, 1);
        assertThat(dashboard().nextGames().furtherOpenGames()).isEqualTo(1);
    }

    @Test
    @DisplayName("Games in play - should show the Games that kicked off and have no Result, with the player's Bet")
    void showsGamesInPlay() {
        insertGame("no-bet", "a", NOW);
        insertGame("bet", "a", NOW.minusHours(1));
        insertGame("over", "a", NOW.minusHours(3));
        insertGame("next", "a", NOW.plusMinutes(1));
        enterResult("over", 1, 0);
        insertBet("me", "bet", 2, 0, 3);

        assertThat(dashboard().gamesInPlay()).extracting(BetGameRes::id).containsExactly("bet", "no-bet");
        assertThat(dashboard().gamesInPlay().getFirst().bet())
                .extracting(BetRes::scoreTeamHome, BetRes::scoreTeamGuest, BetRes::joker).containsExactly(2, 0, 3);
        assertThat(dashboard().gamesInPlay().getLast().bet()).isNull();
    }

    @Test
    @DisplayName("Latest Results - should show the five most recently changed Results, with the Points of the Bets")
    void showsLatestResults() {
        insertGames("g", 6, NOW.minusDays(3));
        IntStream.rangeClosed(1, 6)
                .forEach(i -> enterResult("g" + i, 2, 1, NOW.minusHours(i), NOW.minusHours(i)));
        insertBet("me", "g1", 2, 1, 2);
        insertBet("me", "g2", 1, 0, 1);
        insertBet("me", "g3", 0, 3, 3);
        insertBet("me", "g6", 2, 1, 3);

        assertThat(dashboard().latestResults().games()).extracting(result -> result.game().id())
                .containsExactly("g1", "g2", "g3", "g4", "g5");
        assertThat(dashboard().latestResults().games().getFirst().game().bet().points().total()).isEqualTo(20);
        assertThat(dashboard().latestResults().points()).isEqualTo(28);
    }

    @Test
    @DisplayName("Latest Results - should mark a Result modification, but not a Result correction")
    void marksModifiedResults() {
        insertGames("g", 3, NOW.minusDays(3));
        enterResult("g1", 1, 0, NOW.minusHours(1), NOW.minusHours(1));
        enterResult("g2", 1, 0, NOW.minusHours(2), NOW.minusHours(2).plusMinutes(5));
        enterResult("g3", 1, 0, NOW.minusHours(4), NOW.minusHours(4).plusMinutes(6));

        assertThat(dashboard().latestResults().games())
                .extracting(result -> result.game().id(), result -> result.isModified())
                .containsExactly(tuple("g1", false), tuple("g2", false), tuple("g3", true));
    }

    @Test
    @DisplayName("Jokers - should show the Joker quota and the group-stage Games still open for betting")
    void showsJokerQuota() {
        insertGame("started", "a", NOW.minusHours(1));
        insertGames("g", 3, NOW);
        insertGame("knockout", "final", NOW.plusDays(9));
        insertBet("me", "started", 1, 0, 2);
        insertBet("me", "g1", 1, 0, 3);
        insertBet("me", "g2", 1, 0, 3);

        assertThat(dashboard().jokers().quota()).isEqualTo(new JokerQuota(9, 4, 10, 6));
        assertThat(dashboard().jokers().groupStageGamesOpenForBetting()).isEqualTo(3);
    }

    @Test
    @DisplayName("Jokers - should warn once the group-stage Games left are at most the unused Jokers plus five")
    void warnsAboutUnusedJokers() {
        insertGames("used", 14, NOW.minusDays(2));
        IntStream.rangeClosed(1, 10).forEach(i -> insertBet("me", "used" + i, 1, 0, 2));
        IntStream.rangeClosed(11, 14).forEach(i -> insertBet("me", "used" + i, 1, 0, 3));
        insertGames("g", 8, NOW);
        assertThat(dashboard().jokers().isRunningOut()).isFalse();

        setNow(NOW.plusHours(1));
        assertThat(dashboard().jokers().isRunningOut()).isTrue();

        insertBet("me", "g7", 1, 0, 3);
        insertBet("me", "g8", 1, 0, 3);
        setNow(NOW.plusHours(4));
        assertThat(dashboard().jokers().isRunningOut()).isFalse();
    }

    @Test
    @DisplayName("Standing - should show the Ranking, its movement and the gap to the next player with more Points")
    void showsStanding() {
        confirm("me", 20, 0);
        insertUser("tied");
        confirm("tied", 20, 10);
        insertPlayer("above", 23);
        insertPlayer("leader", 30);
        insertPlayer("below", 5);

        assertThat(dashboard().standing())
                .isEqualTo(new StandingRes(true, 3, 2, 20, Optional.of(new PointsGapRes(3, 2)), 5));

        SecurityHelper.mockUserLogin(authService, "leader");
        assertThat(dashboard().standing()).isEqualTo(new StandingRes(true, 1, 0, 30, Optional.empty(), 5));
    }

    @Test
    @DisplayName("Standing - should show a pending player the Ranking their Points would give, and leave them out")
    void showsWouldBeRanking() {
        storeTotal("me", 20, 20);
        insertPlayer("leader", 30);
        insertPlayer("tied", 20);
        insertPlayer("below", 5);

        assertThat(dashboard().standing()).isEqualTo(new StandingRes(false, 2, 0, 20, Optional.empty(), 3));
        assertThat(dashboard().leaderboard()).extracting(entry -> entry.ranking().id())
                .containsExactly("leader", "tied", "below");
    }

    @Test
    @DisplayName("Leaderboard - should show the top three, the player and their neighbours, filled up to ten places")
    void showsLeaderboardExcerpt() {
        IntStream.rangeClosed(1, 14).forEach(i -> insertPlayer("p" + i, 100 - i));
        confirm("me", 0);

        assertThat(dashboard().leaderboard()).extracting(entry -> entry.ranking().id(), entry -> entry.position())
                .containsExactly(
                        tuple("p1", 1), tuple("p2", 2), tuple("p3", 3), tuple("p4", 4), tuple("p5", 5),
                        tuple("p6", 6), tuple("p7", 7), tuple("p8", 8), tuple("p14", 14), tuple("me", 15)
                );
        assertThat(dashboard().leaderboard()).filteredOn(entry -> entry.isMe())
                .extracting(entry -> entry.ranking().id()).containsExactly("me");
    }

    @Test
    @DisplayName("Statistics - should show the player's own and the average over all approved players")
    void showsStatistics() {
        confirm("me", 0);
        insertPlayer("other", 0);
        insertUser("pending");
        insertGames("g", 2, NOW.minusDays(1));
        insertGame("open", "a", NOW.plusDays(1));
        enterResult("g1", 2, 1);
        enterResult("g2", 0, 0);
        insertBet("me", "g1", 2, 1, 2);
        insertBet("me", "g2", 2, 1, 3);
        insertBet("me", "open", 2, 1, 3);
        insertBet("other", "g1", 1, 0, 1);
        insertBet("pending", "g1", 2, 1, 3);

        assertThat(dashboard().statistics().mine()).isEqualTo(new ScoringStatistics(1, 10, 1, 50));
        assertThat(dashboard().statistics().average()).isEqualTo(new ScoringStatistics(0.5, 7.5, 0.5, 75));
    }

    @Test
    @DisplayName("Jackpot - should show the fees of the approved players and the payouts, without names before the end")
    void showsJackpot() {
        confirm("me", 10);
        IntStream.rangeClosed(1, 2).forEach(i -> insertPlayer("p" + i, 20 + i));
        insertUser("pending");

        assertThat(dashboard().jackpot().amount()).isEqualTo(30);
        assertThat(dashboard().jackpot().players()).isEqualTo(3);
        assertThat(dashboard().jackpot().paidPlaces())
                .extracting(PaidPlaceRes::place, PaidPlaceRes::share, PaidPlaceRes::amount, PaidPlaceRes::winner)
                .containsExactly(
                        tuple(1, 40, new BigDecimal("12.00"), Optional.empty()),
                        tuple(2, 25, new BigDecimal("7.50"), Optional.empty()),
                        tuple(3, 20, new BigDecimal("6.00"), Optional.empty()),
                        tuple(4, 10, new BigDecimal("3.00"), Optional.empty()),
                        tuple(5, 5, new BigDecimal("1.50"), Optional.empty())
                );
    }

    @Test
    @DisplayName("Finished - should name the winners and show the player's numbers")
    void showsFinished() {
        confirm("me", 20);
        insertPlayer("winner", 30);
        insertGame("g1", "a", NOW.minusDays(3));
        insertGame("g2", "a", NOW.minusDays(2));
        insertGame("g3", "final", NOW.minusDays(1));
        List.of("g1", "g2", "g3").forEach(game -> enterResult(game, 2, 1));
        insertBet("me", "g1", 2, 1, 1);
        insertBet("me", "g2", 1, 0, 3);

        DashboardData dashboard = dashboard();
        assertThat(dashboard.before()).isEmpty();
        assertThat(dashboard.jackpot().paidPlaces()).extracting(PaidPlaceRes::winner).containsExactly(
                Optional.of(new WinnerRes("winner", false)), Optional.of(new WinnerRes("me", true)),
                Optional.empty(), Optional.empty(), Optional.empty()
        );
        assertThat(dashboard.finished().orElseThrow().bestBet().orElseThrow().id()).isEqualTo("g2");
        assertThat(dashboard.finished().orElseThrow().betsPlaced()).isEqualTo(2);
        assertThat(dashboard.finished().orElseThrow().games()).isEqualTo(3);
    }

    @Test
    @DisplayName("Before - should show the first kick-off and how many of the possible Bets are placed")
    void showsBefore() {
        assertThat(dashboard().before()).contains(new BeforeRes(Optional.empty(), 0, 0));

        insertGames("g", 3, NOW);
        insertBet("me", "g2", 1, 0, 1);

        assertThat(dashboard().before()).contains(new BeforeRes(Optional.of(NOW.plusHours(1)), 1, 3));
        assertThat(dashboard().finished()).isEmpty();
    }

    @Test
    @DisplayName("Application - should show whether it is approved, denied or pending, with the payment while pending")
    void showsApplication() {
        ApplicationRes pending = new ApplicationRes(
                ApplicationStatus.PENDING, Optional.of(new PaymentRes(10, "079 000 00 00"))
        );
        assertThat(dashboard().application()).isEqualTo(pending);

        applicationService.approveUser("me");
        assertThat(dashboard().application())
                .isEqualTo(new ApplicationRes(ApplicationStatus.APPROVED, Optional.empty()));

        applicationService.denyUser("me");
        assertThat(dashboard().application()).isEqualTo(new ApplicationRes(ApplicationStatus.DENIED, Optional.empty()));

        set("me", "application_reviewed_at = null");
        assertThat(dashboard().application()).isEqualTo(pending);
    }

    @Test
    @DisplayName("Host - should count the open Applications and the Games without a Result, only for an admin")
    void showsHostCounts() {
        confirm("me", 0);
        List.of("pending", "denied", "gone").forEach(this::insertUser);
        set("denied", "application_reviewed_at = now(), user_application_status = 2");
        set("gone", "deleted_at = now()");
        insertGames("g", 3, NOW.minusHours(3));
        insertGame("next", "a", NOW.plusHours(1));
        enterResult("g1", 1, 0);
        assertThat(dashboard().host()).isEmpty();

        set("me", "role = 1");
        assertThat(dashboard().host()).contains(new HostCountsRes(1, 2));
    }

    @Test
    @DisplayName("Home - should count the confirmed players and hand out the payout shares")
    void showsHome() {
        assertThat(dashboardService.getHomeData().players()).isZero();

        insertUser("other");
        set("other", "email_verified_at = now()");
        applicationService.approveUser("other");

        assertThat(dashboardService.getHomeData().players()).isEqualTo(1);
        assertThat(dashboardService.getHomeData().payoutShares()).containsExactly(40, 25, 20, 10, 5);
    }
}

package ch.no1hardy.service.dashboard.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.bet.JokerStatusService;
import ch.no1hardy.service.dashboard.config.ParticipationProperties;
import ch.no1hardy.service.dashboard.web.ApplicationRes;
import ch.no1hardy.service.dashboard.web.ApplicationStatus;
import ch.no1hardy.service.dashboard.web.BeforeRes;
import ch.no1hardy.service.dashboard.web.DashboardData;
import ch.no1hardy.service.dashboard.web.FinishedRes;
import ch.no1hardy.service.dashboard.web.HomeRes;
import ch.no1hardy.service.dashboard.web.HostCountsRes;
import ch.no1hardy.service.dashboard.web.JackpotRes;
import ch.no1hardy.service.dashboard.web.LatestResultsRes;
import ch.no1hardy.service.dashboard.web.PaymentRes;
import ch.no1hardy.service.dashboard.web.StatisticsRes;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.LatestResultRes;
import ch.no1hardy.service.game.TournamentPhase;
import ch.no1hardy.service.game.TournamentService;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class DashboardService {
    private final ParticipationProperties participation;
    private final JackpotService jackpotService;
    private final AuthService authService;
    private final UserLookup userLookup;
    private final TournamentService tournamentService;
    private final GameService gameService;
    private final BetLookup betLookup;
    private final JokerStatusService jokerStatusService;
    private final LeaderboardService leaderboardService;
    private final PointsBreakdownService pointsBreakdownService;

    public DashboardData getDashboard() throws NotLoggedInException {
        UserInfo user = getLoggedInUser();
        TournamentPhase phase = tournamentService.getPhase();
        List<RankingRes> leaderboard = leaderboardService.getLeaderboard();
        List<BetGameRes> gamesInPlay = gameService.getGamesInPlay();

        return new DashboardData(
                phase,
                getApplication(user),
                user.isAdmin()
                        ? Optional.of(new HostCountsRes(userLookup.countOpenApplications(), gamesInPlay.size()))
                        : Optional.empty(),
                gameService.getNextGames(),
                gamesInPlay,
                getLatestResults(),
                jokerStatusService.getStatus(user.id()),
                leaderboardService.getStanding(user.id()),
                leaderboardService.getExcerpt(user.id()),
                getStatistics(user.id(), leaderboard),
                getJackpot(user.id(), phase, leaderboard),
                phase == TournamentPhase.BEFORE ? Optional.of(getBefore(user.id())) : Optional.empty(),
                phase == TournamentPhase.FINISHED ? Optional.of(getFinished(user.id())) : Optional.empty()
        );
    }

    private ApplicationRes getApplication(UserInfo user) {
        if (user.isApproved()) return new ApplicationRes(ApplicationStatus.APPROVED, Optional.empty());
        if (user.isDenied()) return new ApplicationRes(ApplicationStatus.DENIED, Optional.empty());

        return new ApplicationRes(
                ApplicationStatus.PENDING,
                Optional.of(new PaymentRes(participation.fee(), participation.twintNumber()))
        );
    }

    private LatestResultsRes getLatestResults() {
        List<LatestResultRes> results = gameService.getLatestResults();
        int points = results.stream()
                .mapToInt(result -> result.game().earnedPoints())
                .sum();
        return new LatestResultsRes(points, results);
    }

    private StatisticsRes getStatistics(String userId, List<RankingRes> leaderboard) {
        return new StatisticsRes(
                pointsBreakdownService.getStatistics(userId),
                pointsBreakdownService.getAverageStatistics(leaderboard.stream().map(RankingRes::id).toList())
        );
    }

    private JackpotRes getJackpot(String userId, TournamentPhase phase, List<RankingRes> leaderboard) {
        return phase == TournamentPhase.FINISHED
                ? jackpotService.getWonJackpot(leaderboard, userId)
                : jackpotService.getOpenJackpot(leaderboard.size());
    }

    private BeforeRes getBefore(String userId) {
        return new BeforeRes(
                tournamentService.findFirstKickoff(), betLookup.countActiveBets(userId), gameService.countActiveGames()
        );
    }

    private FinishedRes getFinished(String userId) {
        return new FinishedRes(
                pointsBreakdownService.findBestBet(userId).map(bet -> gameService.getGame(bet.gameId())),
                betLookup.countActiveBets(userId),
                gameService.countActiveGames()
        );
    }

    private UserInfo getLoggedInUser() {
        return authService.getLoggedInUserId()
                .flatMap(userLookup::findUser)
                .orElseThrow(NotLoggedInException::new);
    }

    public HomeRes getHomeData() {
        int players = userLookup.getConfirmedUsers().size();
        return new HomeRes(
                jackpotService.getOpenJackpot(players).amount(), players, gameService.countActiveGames(),
                participation.payoutShares()
        );
    }
}

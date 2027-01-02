package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.bet.JokerStatusRes;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.LatestResultsRes;
import ch.no1hardy.service.game.NextGamesRes;
import ch.no1hardy.service.game.TournamentPhase;
import ch.no1hardy.service.leaderboard.LeaderboardEntryRes;
import ch.no1hardy.service.leaderboard.StandingRes;

import java.util.List;
import java.util.Optional;

public record DashboardData(
        TournamentPhase phase,
        ApplicationRes application,
        Optional<HostCountsRes> host,
        NextGamesRes nextGames,
        List<BetGameRes> gamesInPlay,
        LatestResultsRes latestResults,
        JokerStatusRes jokers,
        StandingRes standing,
        List<LeaderboardEntryRes> leaderboard,
        StatisticsRes statistics,
        JackpotRes jackpot,
        Optional<BeforeRes> before,
        Optional<FinishedRes> finished
) {
}

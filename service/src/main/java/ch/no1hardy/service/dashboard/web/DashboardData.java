package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.leaderboard.RankingRes;

import java.util.List;

public record DashboardData(
        List<RankingRes> leaderboardPreview,
        UserSummary userSummary,
        Statistics stats,
        GlobalStatistics globalStats,
        List<BetGameRes> upcomingGames,
        List<BetGameRes> recentResults
) {
}

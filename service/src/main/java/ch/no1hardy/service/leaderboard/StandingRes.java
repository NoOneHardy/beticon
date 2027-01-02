package ch.no1hardy.service.leaderboard;

import java.util.Optional;

public record StandingRes(
        boolean isRanked,
        int ranking,
        int movement,
        int points,
        Optional<PointsGapRes> gap,
        int rankedPlayers
) {
}

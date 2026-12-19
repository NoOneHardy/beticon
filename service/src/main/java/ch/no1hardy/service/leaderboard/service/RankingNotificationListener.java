package ch.no1hardy.service.leaderboard.service;

import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.scoring.PointsRescored;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@AllArgsConstructor
class RankingNotificationListener {
    private final LeaderboardService leaderboardService;
    private final NotificationService notificationService;

    // inside the transaction of the Result entry, so it must not throw: a failure here would undo the Result
    @EventListener
    void notifyRankingMovement(PointsRescored event) {
        try {
            notificationService.sendOrLogFailure(
                    leaderboardService.getLeaderboard().stream()
                            .filter(ranking -> movement(ranking) != 0)
                            .map(ranking -> message(ranking, event.resultId()))
                            .toList()
            );
        } catch (RuntimeException e) {
            log.error("Notifying the users about their Ranking movement failed", e);
        }
    }

    private int movement(RankingRes ranking) {
        return ranking.prevRanking() - ranking.ranking();
    }

    private NotificationMessage message(RankingRes ranking, String resultId) {
        int movement = movement(ranking);
        boolean isUp = movement > 0;
        String content = String.format(
                "%s, du bist in der Rangliste um %d %s %s.",
                isUp ? "Gratuliere" : "Schade",
                Math.abs(movement),
                Math.abs(movement) == 1 ? "Platz" : "Plätze",
                isUp ? "aufgestiegen" : "abgestiegen"
        );
        return new NotificationMessage(
                List.of(ranking.id()), NotificationType.RANKING_UPDATE, isUp ? "Aufstieg!" : "Abstieg!", content,
                "/leaderboard", Optional.of(resultId)
        );
    }
}

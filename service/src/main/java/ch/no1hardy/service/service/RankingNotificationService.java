package ch.no1hardy.service.service;

import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class RankingNotificationService {
    private final LeaderboardService leaderboardService;
    private final NotificationService notificationService;

    public void notifyUsersRankingChange() {
        try {
            notificationService.sendOrLogFailure(
                    leaderboardService.getLeaderboard().stream()
                            .filter(ranking -> movement(ranking) != 0)
                            .map(this::message)
                            .toList()
            );
        } catch (RuntimeException e) {
            log.error("Notifying the users about their ranking change failed", e);
        }
    }

    private int movement(RankingRes ranking) {
        return ranking.prevRanking() - ranking.ranking();
    }

    private NotificationMessage message(RankingRes ranking) {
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
                "/leaderboard"
        );
    }
}

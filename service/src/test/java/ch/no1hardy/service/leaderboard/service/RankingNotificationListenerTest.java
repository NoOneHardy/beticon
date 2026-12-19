package ch.no1hardy.service.leaderboard.service;

import ch.no1hardy.service.leaderboard.LeaderboardModuleTestBase;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.scoring.PointsRescored;
import ch.no1hardy.service.scoring.PointsTotal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RankingNotificationListenerTest extends LeaderboardModuleTestBase {
    @Autowired
    private ApplicationEventPublisher publisher;

    private static NotificationMessage message(String id, String title, String content) {
        return new NotificationMessage(
                List.of(id), NotificationType.RANKING_UPDATE, title, content, "/leaderboard", Optional.of("r1")
        );
    }

    @Test
    @DisplayName("should tell each user how far they moved, and nothing to who did not")
    void tellsMovement() {
        confirmedUsersWith(
                Map.of(
                        "a", new PointsTotal(50, 30),
                        "b", new PointsTotal(40, 50),
                        "c", new PointsTotal(30, 20),
                        "d", new PointsTotal(20, 40),
                        "e", new PointsTotal(10, 10)
                )
        );

        publisher.publishEvent(new PointsRescored("g1", "r1"));

        verify(notificationService).sendOrLogFailure(
                List.of(
                        message("a", "Aufstieg!", "Gratuliere, du bist in der Rangliste um 2 Plätze aufgestiegen."),
                        message("b", "Abstieg!", "Schade, du bist in der Rangliste um 1 Platz abgestiegen."),
                        message("c", "Aufstieg!", "Gratuliere, du bist in der Rangliste um 1 Platz aufgestiegen."),
                        message("d", "Abstieg!", "Schade, du bist in der Rangliste um 2 Plätze abgestiegen.")
                )
        );
    }

    @Test
    @DisplayName("should not fail the publisher when the ranking fails")
    void logsFailedRanking() {
        when(userLookup.getConfirmedUsers()).thenReturn(List.of());
        when(pointsService.getTotalsByUserId(any())).thenThrow(new IllegalStateException("ranking failed"));

        assertDoesNotThrow(() -> publisher.publishEvent(new PointsRescored("g1", "r1")));

        verifyNoInteractions(notificationService);
    }
}

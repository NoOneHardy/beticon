package ch.no1hardy.service.service;

import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RankingNotificationServiceTest {
    private final LeaderboardService leaderboardService = Mockito.mock();
    private final NotificationService notificationService = Mockito.mock();
    private final RankingNotificationService service = new RankingNotificationService(
            leaderboardService, notificationService
    );

    private static RankingRes ranking(String id, int previous, int current) {
        return new RankingRes(id, "name-" + id, null, 0, previous, current);
    }

    private static NotificationMessage message(String id, String title, String content) {
        return new NotificationMessage(List.of(id), NotificationType.RANKING_UPDATE, title, content, "/leaderboard");
    }

    @Test
    @DisplayName("notifyUsersRankingChange() - should tell each user how far they moved, and nothing to who did not")
    void tellsMovement() {
        when(leaderboardService.getLeaderboard()).thenReturn(
                List.of(
                        ranking("a", 3, 1), ranking("b", 1, 2), ranking("c", 4, 3), ranking("d", 2, 4),
                        ranking("e", 5, 5)
                )
        );

        service.notifyUsersRankingChange();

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
    @DisplayName("notifyUsersRankingChange() - should not fail the caller when the ranking fails")
    void logsFailedRanking() {
        when(leaderboardService.getLeaderboard()).thenThrow(new IllegalStateException("ranking failed"));

        assertDoesNotThrow(service::notifyUsersRankingChange);

        verifyNoInteractions(notificationService);
    }
}

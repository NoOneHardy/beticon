package ch.no1hardy.service.service;

import ch.no1hardy.service.model.game.GameInfo;
import ch.no1hardy.service.team.TeamService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
class NotificationDeliveryTest {
    @Autowired
    private NotificationService service;
    @Autowired
    private TransactionTemplate transaction;

    private final GameInfo game = new GameInfo(
            "game-1", "group-1", LocalDateTime.now(), false, "team-1", "team-2", Optional.empty()
    );

    @MockitoBean
    private UserService userService;
    @MockitoBean
    private LeaderboardService leaderboardService;
    @MockitoBean
    private TeamService teamService;
    @MockitoBean
    private GlobalDataService globalDataService;

    @Test
    @DisplayName("notifyUsersRankingChange() - should deliver after the commit, with the ranking at the time of the call")
    void deliversAfterCommit() {
        transaction.executeWithoutResult(status -> {
            service.notifyUsersRankingChange();
            verify(leaderboardService).getLeaderboard();
            verify(globalDataService, never()).updateGlobalData();
        });

        verify(leaderboardService).getLeaderboard();
        verify(globalDataService).updateGlobalData();
    }

    @Test
    @DisplayName("notifyUsersRankingChange() - should deliver nothing when the transaction is rolled back")
    void dropsOnRollback() {
        transaction.executeWithoutResult(status -> {
            service.notifyUsersRankingChange();
            status.setRollbackOnly();
        });

        verify(globalDataService, never()).updateGlobalData();
    }

    @Test
    @DisplayName("notifyUsersRankingChange() - should deliver at once without a transaction")
    void deliversAtOnceWithoutTransaction() {
        service.notifyUsersRankingChange();

        verify(globalDataService).updateGlobalData();
    }

    @Test
    @DisplayName("notifyUsersRankingChange() - should not fail the caller when the ranking or the delivery fails")
    void logsFailedRankingChange() {
        when(leaderboardService.getLeaderboard()).thenThrow(new IllegalStateException("ranking failed"));
        assertDoesNotThrow(() -> transaction.executeWithoutResult(status -> service.notifyUsersRankingChange()));

        doReturn(List.of()).when(leaderboardService).getLeaderboard();
        doThrow(new IllegalStateException("delivery failed")).when(globalDataService).updateGlobalData();
        assertDoesNotThrow(() -> transaction.executeWithoutResult(status -> service.notifyUsersRankingChange()));
        verify(globalDataService).updateGlobalData();
    }

    @Test
    @DisplayName("notifyUsersNewResult() - should not fail the caller when the delivery fails")
    void logsFailedNewResult() {
        doThrow(new IllegalStateException("delivery failed")).when(globalDataService).updateGlobalData();

        assertDoesNotThrow(() -> service.notifyUsersNewResult(game));
        verify(globalDataService).updateGlobalData();
    }

    @Test
    @DisplayName("notifyUsersNewGame() - should fail the caller when the delivery fails")
    void failsOnFailedNewGame() {
        doThrow(new IllegalStateException("delivery failed")).when(globalDataService).updateGlobalData();

        assertThrows(IllegalStateException.class, () -> service.notifyUsersNewGame(game));
    }
}

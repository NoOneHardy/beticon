package ch.no1hardy.service.leaderboard;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.scoring.PointsTotal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class LeaderboardServiceTest extends LeaderboardModuleTestBase {
    @Autowired
    private LeaderboardService service;

    @Test
    @DisplayName("getLeaderboard() - should rank by the total, and the previous Ranking by the last reviewed Points")
    void ranksByTotal() {
        confirmedUsersWith(
                Map.of(
                        "user-1", new PointsTotal(100, 50),
                        "user-2", new PointsTotal(200, 150),
                        "user-3", new PointsTotal(200, 100),
                        "user-4", new PointsTotal(150, 0)
                )
        );

        assertThat(service.getLeaderboard()).extracting(RankingRes::id, RankingRes::prevRanking, RankingRes::ranking)
                .containsExactly(
                        tuple("user-2", 1, 1), tuple("user-3", 2, 1), tuple("user-4", 4, 3), tuple("user-1", 3, 4)
                );
    }

    @Test
    @DisplayName("getUserLeaderboard() - should answer with the ranking above, the user's own and the one below, null where there is none")
    void slimsToNeighbours() {
        confirmedUsersWith(
                Map.of("a", new PointsTotal(30, 0), "b", new PointsTotal(20, 0), "c", new PointsTotal(10, 0))
        );

        SecurityHelper.mockUserLogin(authService, "a");
        assertThat(service.getUserLeaderboard()).extracting(ranking -> ranking == null ? null : ranking.id())
                .containsExactly(null, "a", "b");

        SecurityHelper.mockUserLogin(authService, "b");
        assertThat(service.getUserLeaderboard()).extracting(RankingRes::id).containsExactly("a", "b", "c");
    }

    @Test
    @DisplayName("getUserLeaderboard() - should need a logged-in user")
    void needsLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertThatThrownBy(() -> service.getUserLeaderboard()).isInstanceOf(NotLoggedInException.class);
    }
}

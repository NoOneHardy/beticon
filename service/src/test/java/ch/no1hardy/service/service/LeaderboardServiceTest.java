package ch.no1hardy.service.service;

import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
public class LeaderboardServiceTest {
    @Autowired
    private LeaderboardService service;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PointsService pointsService;

    @Test
    void shouldCalculateLeaderboard() {
        User user1 = new User();
        user1.setId("user-1");
        user1.approve();

        User user2 = new User();
        user2.setId("user-2");
        user2.approve();

        User user3 = new User();
        user3.setId("user-3");
        user3.approve();

        User user4 = new User();
        user4.setId("user-4");
        user4.approve();

        when(userService.listConfirmedRaw()).thenReturn(List.of(user1, user2, user3, user4));

        when(pointsService.getTotalsByUserId(any())).thenReturn(
                Map.of(
                        "user-1", new PointsTotal(100, 50),
                        "user-2", new PointsTotal(200, 150),
                        "user-3", new PointsTotal(200, 100),
                        "user-4", new PointsTotal(150, 0)
                )
        );

        List<RankingRes> res = service.getLeaderboard();

        assertEquals(user1.getId(), res.get(3).id());
        assertEquals(user2.getId(), res.get(0).id());
        assertEquals(user3.getId(), res.get(1).id());
        assertEquals(user4.getId(), res.get(2).id());
    }
}

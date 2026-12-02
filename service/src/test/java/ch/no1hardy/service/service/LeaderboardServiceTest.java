package ch.no1hardy.service.service;

import ch.no1hardy.service.user.UserInfos;
import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import ch.no1hardy.service.front.leaderboard.RankingRes;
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
    private UserLookup userLookup;

    @MockitoBean
    private PointsService pointsService;

    @Test
    void shouldCalculateLeaderboard() {
        UserInfo user1 = UserInfos.userInfo("user-1");
        UserInfo user2 = UserInfos.userInfo("user-2");
        UserInfo user3 = UserInfos.userInfo("user-3");
        UserInfo user4 = UserInfos.userInfo("user-4");
        when(userLookup.getConfirmedUsers()).thenReturn(List.of(user1, user2, user3, user4));

        when(pointsService.getTotalsByUserId(any())).thenReturn(
                Map.of(
                        "user-1", new PointsTotal(100, 50),
                        "user-2", new PointsTotal(200, 150),
                        "user-3", new PointsTotal(200, 100),
                        "user-4", new PointsTotal(150, 0)
                )
        );

        List<RankingRes> res = service.getLeaderboard();

        assertEquals(user1.id(), res.get(3).id());
        assertEquals(user2.id(), res.get(0).id());
        assertEquals(user3.id(), res.get(1).id());
        assertEquals(user4.id(), res.get(2).id());
    }
}

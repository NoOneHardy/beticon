package ch.no1hardy.service.leaderboard;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserInfos;
import ch.no1hardy.service.user.UserLookup;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class LeaderboardModuleTestBase {
    @MockitoBean
    protected UserLookup userLookup;

    @MockitoBean
    protected PointsService pointsService;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected NotificationService notificationService;

    protected void confirmedUsersWith(Map<String, PointsTotal> totals) {
        List<UserInfo> users = totals.keySet().stream().sorted().map(UserInfos::userInfo).toList();
        when(userLookup.getConfirmedUsers()).thenReturn(users);
        users.forEach(user -> when(userLookup.findUser(user.id())).thenReturn(Optional.of(user)));
        when(pointsService.getTotalsByUserId(any())).thenReturn(totals);
    }
}

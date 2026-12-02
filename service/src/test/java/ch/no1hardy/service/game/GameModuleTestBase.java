package ch.no1hardy.service.game;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.service.UserLookup;
import ch.no1hardy.service.team.TeamService;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class GameModuleTestBase {
    @MockitoBean
    protected TeamService teamService;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected NotificationService notificationService;

    @MockitoBean
    protected UserLookup userLookup;

    @MockitoBean
    protected BetLookup betLookup;

    @MockitoBean
    protected PointsLookup pointsLookup;
}

package ch.no1hardy.service.game;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.service.NotificationService;
import ch.no1hardy.service.team.TeamService;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * The game module alone, with what it needs from other modules mocked.
 */
@ApplicationModuleTest(verifyAutomatically = false)
public abstract class GameModuleTestBase {
    @MockitoBean
    protected TeamService teamService;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected NotificationService notificationService;

    @MockitoBean
    protected BetLookup betLookup;

    @MockitoBean
    protected PointsLookup pointsLookup;
}

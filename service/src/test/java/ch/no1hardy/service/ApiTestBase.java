package ch.no1hardy.service;

import ch.no1hardy.service.user.service.ApplicationService;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.CredentialsLookup;
import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.user.service.ProfileService;
import ch.no1hardy.service.user.service.SignupService;
import ch.no1hardy.service.bet.service.BetPlacementService;
import ch.no1hardy.service.dashboard.service.DashboardService;
import ch.no1hardy.service.envelope.web.ApiResponseAdvice;
import ch.no1hardy.service.auth.config.SecurityConfiguration;
import ch.no1hardy.service.auth.service.LoginService;
import ch.no1hardy.service.shared.error.GlobalExceptionHandler;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.envelope.service.GlobalDataService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.service.JwtService;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.scoring.service.RescoringService;
import ch.no1hardy.service.team.TeamService;
import ch.no1hardy.service.notification.service.NotificationPreferenceService;
import ch.no1hardy.service.user.service.EmailVerificationService;
import ch.no1hardy.service.user.service.PasswordResetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

/**
 * Base for API tests: drives the real HTTP layer (routing, security, JSON parsing, response envelope)
 * through a @WebMvcTest MockMvc slice while every service is mocked. All API tests share one Spring context because they
 * declare the same mocks here.
 */
@WebMvcTest
@Import({SecurityConfiguration.class, GlobalExceptionHandler.class, ApiResponseAdvice.class})
public abstract class ApiTestBase {
    @TestConfiguration
    static class SecurityMockMvcCustomizerConfig {
        @Bean
        MockMvcBuilderCustomizer securityMockMvcBuilderCustomizer() {
            return builder -> builder.apply(SecurityMockMvcConfigurers.springSecurity());
        }
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @MockitoBean
    protected EmailVerificationService emailVerificationService;

    @MockitoBean
    protected PasswordResetService passwordResetService;

    @MockitoBean
    protected ProfileService profileService;

    @MockitoBean
    protected SignupService signupService;

    @MockitoBean
    protected CredentialsLookup credentialsLookup;

    @MockitoBean
    protected LoginHooks loginHooks;

    @MockitoBean
    protected NotificationService notificationService;

    @MockitoBean
    protected JwtService jwtService;

    @MockitoBean
    protected LoginService loginService;

    @MockitoBean
    protected AuthService authService;

    @MockitoBean
    protected GameService gameService;

    @MockitoBean
    protected BetPlacementService betPlacementService;

    @MockitoBean
    protected GroupService groupService;

    @MockitoBean
    protected TeamService teamService;

    @MockitoBean
    protected NotificationPreferenceService notificationPreferenceService;

    @MockitoBean
    protected ApplicationService applicationService;

    @MockitoBean
    protected RescoringService rescoringService;

    @MockitoBean
    protected DashboardService dashboardService;

    @MockitoBean
    protected LeaderboardService leaderboardService;

    @MockitoBean
    protected GlobalDataService globalDataService;

    @MockitoBean
    protected AuthenticationProvider authenticationProvider;

    @MockitoBean
    protected UserDetailsService userDetailsService;
}

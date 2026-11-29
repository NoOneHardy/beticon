package ch.no1hardy.service.auth;

import ch.no1hardy.service.auth.domain.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

public class AuthServiceTest {
    private AuthService authService;
    private SecurityContext securityContext;
    private Authentication authentication;

    @BeforeEach
    void beforeEach() {
        securityContext = Mockito.mock(SecurityContext.class);
        authentication = Mockito.mock(Authentication.class);

        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);

        authService = new AuthService();
    }

    @Test
    @DisplayName("boolean isAuthenticated() - should return false when no user is logged in")
    void isAuthenticated01() {
        when(securityContext.getAuthentication()).thenReturn(null);
        assertFalse(authService.isAuthenticated());
    }

    @Test
    @DisplayName("boolean isAuthenticated() - should return false when anonymous user is logged in")
    void isAuthenticated02() {
        when(authentication.getPrincipal()).thenReturn("anonymousUser");
        assertFalse(authService.isAuthenticated());
    }

    @Test
    @DisplayName("boolean isAuthenticated() - should return true when a user is logged in")
    void isAuthenticated03() {
        AuthenticatedUser user = new AuthenticatedUser(new Credentials("test-user-id", "hash", "USER"));
        when(authentication.getPrincipal()).thenReturn(user);

        assertTrue(authService.isAuthenticated());
    }

    @Test
    @DisplayName("Optional<String> getLoggedInUserId() - should return empty when no user is logged in")
    void getLoggedInUserId01() {
        when(securityContext.getAuthentication()).thenReturn(null);
        assertTrue(authService.getLoggedInUserId().isEmpty());
    }

    @Test
    @DisplayName("Optional<String> getLoggedInUserId() - should return empty when no user is logged in")
    void getLoggedInUserId02() {
        when(authentication.getPrincipal()).thenReturn("anonymousUser");
        assertTrue(authService.getLoggedInUserId().isEmpty());
    }

    @Test
    @DisplayName("Optional<String> getLoggedInUserId() - should return the user id if user is logged in")
    void getLoggedInUserId03() {
        AuthenticatedUser user = new AuthenticatedUser(new Credentials("test-user-id", "hash", "USER"));
        when(authentication.getPrincipal()).thenReturn(user);

        assertEquals(Optional.of("test-user-id"), authService.getLoggedInUserId());
    }
}

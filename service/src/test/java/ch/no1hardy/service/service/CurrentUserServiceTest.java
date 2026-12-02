package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CurrentUserServiceTest {
    private final AuthService authService = Mockito.mock(AuthService.class);
    private final UserRepository userRepository = Mockito.mock(UserRepository.class);
    private final CurrentUserService service = new CurrentUserService(authService, userRepository);

    @Test
    @DisplayName("getLoggedInUser() - should return empty when no user is logged in")
    void noLogin() {
        SecurityHelper.mockNoLogin(authService);

        assertThat(service.getLoggedInUser()).isEmpty();
    }

    @Test
    @DisplayName("getLoggedInUser() - should return the logged-in user")
    void loggedIn() {
        User user = new User();
        user.setId("user-1");
        SecurityHelper.mockUserLogin(authService, "user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));

        assertThat(service.getLoggedInUser()).containsSame(user);
    }

    @Test
    @DisplayName("getLoggedInUser() - should return empty if the logged-in user no longer exists")
    void userGone() {
        SecurityHelper.mockUserLogin(authService, "user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        assertThat(service.getLoggedInUser()).isEmpty();
    }
}

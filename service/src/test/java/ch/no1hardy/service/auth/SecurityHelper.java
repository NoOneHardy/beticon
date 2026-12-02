package ch.no1hardy.service.auth;

import java.util.Optional;

import static org.mockito.Mockito.when;

public abstract class SecurityHelper {
    public static void mockUserLogin(AuthService service, String userId) {
        when(service.getLoggedInUserId()).thenReturn(Optional.of(userId));
    }

    public static void mockNoLogin(AuthService service) {
        when(service.getLoggedInUserId()).thenReturn(Optional.empty());
    }
}

package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.user.UserModuleTestBase;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.UserRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

class LoginHooksServiceTest extends UserModuleTestBase {
    @Autowired
    private LoginHooks loginHooks;

    @Test
    @DisplayName("beforeLogin() - should clear the expired verification codes")
    void clearsExpiredCodes() {
        loginHooks.beforeLogin();

        verify(verificationService).clearExpired();
    }

    @Test
    @DisplayName("buildLoginResponse(String) - should answer with the user and the points")
    void buildsResponse() {
        assertThat((UserRes) loginHooks.buildLoginResponse("me-me"))
                .extracting(UserRes::id, UserRes::points).containsExactly("me-me", 12);
        assertThatThrownBy(() -> loginHooks.buildLoginResponse("unknown")).isInstanceOf(UserNotFoundException.class);
    }
}

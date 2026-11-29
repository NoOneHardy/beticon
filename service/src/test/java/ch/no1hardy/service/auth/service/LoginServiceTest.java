package ch.no1hardy.service.auth.service;

import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.auth.CredentialsLookup;
import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
class LoginServiceTest {
    @Autowired
    private LoginService service;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private CredentialsLookup credentialsLookup;

    @MockitoBean
    private LoginHooks loginHooks;

    /** ServiceApplication initialises the storage on startup. */
    @MockitoBean
    private StorageService storageService;

    @BeforeEach
    void beforeEach() {
        Credentials credentials = new Credentials("user-1", passwordEncoder.encode("secret-password"), "USER");
        when(credentialsLookup.findCredentialsByUsername("No1Hardy")).thenReturn(Optional.of(credentials));
        when(credentialsLookup.getCredentials("user-1")).thenReturn(credentials);
    }

    @Test
    @DisplayName("login(String, String) - should return the user id for the right password")
    void acceptsRightPassword() {
        assertThat(service.login("No1Hardy", "secret-password")).isEqualTo("user-1");
    }

    @Test
    @DisplayName("login(String, String) - should ignore whitespace around the username and the password")
    void trimsInput() {
        assertThat(service.login("  No1Hardy  ", "  secret-password  ")).isEqualTo("user-1");
    }

    @Test
    @DisplayName("login(String, String) - should reject a wrong password")
    void rejectsWrongPassword() {
        assertThatThrownBy(() -> service.login("No1Hardy", "wrong-password"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("login(String, String) - should reject an unknown username")
    void rejectsUnknownUsername() {
        assertThatThrownBy(() -> service.login("Nobody", "secret-password"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("login(String, String) - should call the hook before looking up the user, also when the login fails")
    void callsHookFirst() {
        assertThatThrownBy(() -> service.login("Nobody", "secret-password"));

        var order = inOrder(loginHooks, credentialsLookup);
        order.verify(loginHooks).beforeLogin();
        order.verify(credentialsLookup).findCredentialsByUsername("Nobody");
    }
}

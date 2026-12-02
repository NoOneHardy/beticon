package ch.no1hardy.service.auth.service;

import ch.no1hardy.service.auth.CredentialsLookup;
import ch.no1hardy.service.auth.LoginHooks;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginService {
    private final CredentialsLookup credentialsLookup;
    private final LoginHooks loginHooks;
    private final AuthenticationManager authenticationManager;

    /**
     * @return the id of the user who logged in
     */
    public String login(String username, String password) {
        loginHooks.beforeLogin();
        return credentialsLookup.findCredentialsByUsername(username.trim())
                .map(credentials -> {
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(credentials.userId(), password.trim())
                    );
                    return credentials.userId();
                }).orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    }
}

package ch.no1hardy.service.auth;

import ch.no1hardy.service.auth.domain.AuthenticatedUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    public Optional<String> getLoggedInUserId() {
        if (!isAuthenticated()) return Optional.empty();

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Optional.of(((AuthenticatedUser) authentication.getPrincipal()).getUsername());
    }

    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && !authentication.getPrincipal().equals("anonymousUser");
    }
}

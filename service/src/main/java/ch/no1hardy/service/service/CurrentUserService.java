package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * For the old layer packages, which still work on the User entity. Code that moves into a module asks
 * {@link AuthService} for the id instead.
 */
@Service
@AllArgsConstructor
public class CurrentUserService {
    private final AuthService authService;
    private final UserRepository userRepository;

    public Optional<User> getLoggedInUser() {
        return authService.getLoggedInUserId().flatMap(userRepository::findById);
    }
}

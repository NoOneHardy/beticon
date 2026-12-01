package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.UserReq;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class UserValueChecks {
    private final UserRepository repository;

    public boolean isUsernameAvailable(String username) {
        return repository.findByUsername(username).stream().noneMatch(User::isActive);
    }

    public boolean isEmailAvailable(String email) {
        return repository.findByEmail(email).stream().noneMatch(User::isActive);
    }

    void checkAvailable(UserReq dto) {
        if (!isEmailAvailable(dto.email())) throw new UserValidationException(
                "Email " + dto.email() + " is already taken", "Email ist bereits vergeben"
        );

        if (!isUsernameAvailable(dto.username())) throw new UserValidationException(
                "Username " + dto.username() + " is already taken", "Username ist bereits vergeben"
        );
    }
}

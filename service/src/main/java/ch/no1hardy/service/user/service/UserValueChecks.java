package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.domain.EmailAddress;
import ch.no1hardy.service.user.domain.Firstname;
import ch.no1hardy.service.user.domain.Lastname;
import ch.no1hardy.service.user.domain.Password;
import ch.no1hardy.service.user.domain.Username;
import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.UserReq;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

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

    void checkRequired(UserReq dto) {
        requireNotEmpty(dto.username(), "username");
        requireNotEmpty(dto.email(), "email");
        requireNotEmpty(dto.password(), "password");
        requireNotEmpty(dto.firstname(), "firstname");
        requireNotEmpty(dto.lastname(), "lastname");
    }

    void checkGivenValues(UserReq dto) {
        Optional.ofNullable(dto.username()).ifPresent(Username::new);
        Optional.ofNullable(dto.firstname()).ifPresent(Firstname::new);
        Optional.ofNullable(dto.lastname()).ifPresent(Lastname::new);
        Optional.ofNullable(dto.email()).ifPresent(EmailAddress::new);
        Optional.ofNullable(dto.password()).ifPresent(Password::new);
    }

    private void requireNotEmpty(String value, String field) {
        if (value == null || value.isEmpty()) throw new UserValidationException(field);
    }
}

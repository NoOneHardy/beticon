package ch.no1hardy.service.user.service;

import ch.no1hardy.service.service.UserService;
import ch.no1hardy.service.user.mapping.UserMapper;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.CheckRes;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@AllArgsConstructor
public class SignupService {
    private final UserRepository repository;
    private final UserMapper mapper;
    private final UserResponseBuilder responses;
    private final UserValueChecks checks;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;
    private final TransactionTemplate transaction;

    public CheckRes check(String username, String email) {
        return new CheckRes(
                username == null || checks.isUsernameAvailable(username),
                email == null || checks.isEmailAvailable(email)
        );
    }

    public UserRes create(UserReq dto) {
        UserRes response = transaction.execute(status -> store(dto));
        userService.sendEmailVerificationMail(response.id());
        return response;
    }

    private UserRes store(UserReq dto) {
        checks.checkAvailable(dto);
        checks.checkRequired(dto);
        checks.checkGivenValues(dto);
        User user = mapper.toEntity(dto);
        user.setPassword(passwordEncoder.encode(dto.password()));
        repository.save(user);
        return responses.toDto(user);
    }
}

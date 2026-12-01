package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.storage.StorageService;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.mapping.UserMapper;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class ProfileService {
    private static final UserRes NO_USER = new UserRes(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null
    );

    private final UserRepository repository;
    private final UserMapper mapper;
    private final UserResponseBuilder responses;
    private final UserValueChecks checks;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storageService;
    private final AuthService authService;

    public List<UserRes> list() {
        return responses.toDto(repository.findAll().stream().filter(User::isActive).toList());
    }

    public List<UserRes> listAll() {
        return responses.toDto(repository.findAll());
    }

    public UserRes get(String id) {
        return responses.toDto(getUser(id));
    }

    public UserRes getCurrentUser() {
        return findLoggedInUser().map(responses::toDto).orElse(NO_USER);
    }

    @Transactional
    public UserRes update(String id, UserReq dto) {
        checks.checkAvailable(dto);
        checks.checkGivenValues(dto);

        User user = getUser(id);
        if (dto.passwordChange() != null) {
            String oldPassword = dto.passwordChange().currentPassword();
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                throw new UserValidationException("Current password is incorrect", "Aktuelles Passwort ist falsch");
            }
        }

        mapper.update(dto, user);
        if (dto.passwordChange() != null) user.setPassword(passwordEncoder.encode(dto.passwordChange().password()));
        return responses.toDto(repository.save(user));
    }

    @Transactional
    public UserRes update(UserReq dto) {
        User user = findLoggedInUser().orElseThrow(NotLoggedInException::new);
        return update(user.getId(), dto);
    }

    @Transactional
    public UserRes updateAvatar(MultipartFile avatar) {
        User user = findLoggedInUser().orElseThrow(NotLoggedInException::new);
        user.setAvatarUrl(storageService.storeAvatar(avatar, user.getId()));
        return responses.toDto(repository.save(user));
    }

    @Transactional
    public UserRes delete(String id) {
        User user = getUser(id);
        user.delete();
        return responses.toDto(repository.save(user));
    }

    private User getUser(String id) {
        return repository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private Optional<User> findLoggedInUser() {
        return authService.getLoggedInUserId().flatMap(repository::findById);
    }
}

package ch.no1hardy.service.user;

import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class UserLookup {
    private final UserRepository repository;

    public Optional<UserInfo> findUser(String id) {
        return repository.findById(id).map(UserLookup::toInfo);
    }

    public List<UserInfo> getAllUsers() {
        return repository.findAll().stream().map(UserLookup::toInfo).toList();
    }

    public List<String> getActiveUserIds() {
        return repository.findAll().stream().filter(User::isActive).map(User::getId).toList();
    }

    public List<UserInfo> getConfirmedUsers() {
        return getAllUsers().stream().filter(UserInfo::isConfirmed).toList();
    }

    public int countConfirmedUsers() {
        return getConfirmedUsers().size();
    }

    private static UserInfo toInfo(User user) {
        return new UserInfo(
                user.getId(),
                user.getUsername(),
                Optional.ofNullable(user.getAvatarUrl()),
                user.isConfirmed(),
                user.isApproved(),
                user.isDenied()
        );
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class UserLookup {
    private final UserRepository repository;

    public List<UserInfo> getAllUsers() {
        return repository.findAll().stream().map(user -> new UserInfo(user.getId(), user.getUsername())).toList();
    }

    public List<String> getActiveUserIds() {
        return repository.findAll().stream().filter(User::isActive).map(User::getId).toList();
    }
}

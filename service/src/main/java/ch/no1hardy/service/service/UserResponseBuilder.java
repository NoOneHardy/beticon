package ch.no1hardy.service.service;

import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.mapper.UserMapper;
import ch.no1hardy.service.model.user.User;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
public class UserResponseBuilder {
    private final UserMapper mapper;
    private final UserPointsLookup pointsLookup;

    public UserRes toDto(User user) {
        return toDto(List.of(user)).getFirst();
    }

    public List<UserRes> toDto(List<User> users) {
        Map<String, UserPoints> points = pointsLookup.getPointsByUserId(users.stream().map(User::getId).toList());
        return users.stream().map(user -> mapper.toDto(user, points.get(user.getId()))).toList();
    }
}

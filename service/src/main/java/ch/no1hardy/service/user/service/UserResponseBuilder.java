package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.UserPointsLookup;
import ch.no1hardy.service.user.UserPoints;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.mapping.UserMapper;
import ch.no1hardy.service.user.persistence.User;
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

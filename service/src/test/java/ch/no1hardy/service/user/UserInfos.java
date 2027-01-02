package ch.no1hardy.service.user;

import java.util.Optional;

public abstract class UserInfos {
    public static UserInfo userInfo(String id) {
        return userInfo(id, id);
    }

    public static UserInfo userInfo(String id, String username) {
        return new UserInfo(id, username, Optional.empty(), true, true, false, false);
    }
}

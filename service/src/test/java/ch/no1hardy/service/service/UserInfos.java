package ch.no1hardy.service.service;

public abstract class UserInfos {
    public static UserInfo userInfo(String id) {
        return userInfo(id, id);
    }

    public static UserInfo userInfo(String id, String username) {
        return new UserInfo(id, username, null, true, true, false);
    }
}

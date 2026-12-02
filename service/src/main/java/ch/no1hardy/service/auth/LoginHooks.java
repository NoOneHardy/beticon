package ch.no1hardy.service.auth;

public interface LoginHooks {
    /**
     * Called for every login attempt before the credentials are checked, so its effects stay when the login fails.
     */
    void beforeLogin();

    Object buildLoginResponse(String userId);
}

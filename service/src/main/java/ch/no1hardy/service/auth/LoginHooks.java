package ch.no1hardy.service.auth;

public interface LoginHooks {
    /**
     * Called for every login attempt before the credentials are checked, so its effects stay when the login fails.
     */
    void beforeLogin();

    /**
     * The body is an {@code Object} because the response type lives in a module that depends on this one (ADR 0006).
     */
    Object buildLoginResponse(String userId);
}

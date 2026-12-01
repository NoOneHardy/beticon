package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.verification.VerificationService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
class LoginHooksService implements LoginHooks {
    private final ProfileService profileService;
    private final VerificationService verificationService;

    @Override
    @Transactional
    public void beforeLogin() {
        verificationService.clearExpired();
    }

    @Override
    public UserRes buildLoginResponse(String userId) {
        return profileService.get(userId);
    }
}

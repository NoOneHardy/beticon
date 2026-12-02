package ch.no1hardy.service.service;

import ch.no1hardy.service.user.service.UserResponseBuilder;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.verification.VerificationService;
import lombok.RequiredArgsConstructor;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    @Value("${beticon.verification.email.validity}")
    private Integer emailConfirmationValidity;
    @Value("${beticon.verification.password_reset.validity}")
    private Integer passwordResetValidity;

    private final UserRepository repository;
    private final UserResponseBuilder responses;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final VerificationService verificationService;
    private final VerificationMailService verificationMailService;
    private final Logger logger = LoggerFactory.getLogger(UserService.class);

    private void verifyEmail(User user) {
        user.setEmailVerifiedAt(LocalDateTime.now());
        repository.save(user);
    }

    public UserRes verifyEmail(VerifyEmailReq verifyEmailReq) {
        return verificationService.check(verifyEmailReq.code(), VerificationCodeType.EMAIL)
                .flatMap(repository::findById)
                .map(user -> {
                    verifyEmail(user);
                    verificationService.delete(verifyEmailReq.code());
                    return responses.toDto(user);
                })
                .orElseThrow(
                        () -> new VerificationException("Invalid verification code", "Ungültiger Verifizierungscode")
                );
    }

    public boolean sendEmailVerificationMail(String userId) {
        User user = repository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        return sendEmailVerificationMail(user);
    }

    private boolean sendEmailVerificationMail(User user) {
        String code = verificationService
                .issue(user.getId(), VerificationCodeType.EMAIL, this.emailConfirmationValidity);

        return verificationMailService.sendEmailVerificationMail(user, code);
    }

    public boolean sendEmailVerificationMail() {
        User user = authService.getLoggedInUserId().flatMap(repository::findById)
                .orElseThrow(NotLoggedInException::new);
        if (user.isEmailConfirmed()) {
            this.logger
                    .info("Not sending verification email to {} because email is already verified", user.getUsername());
            return false;
        }

        return this.sendEmailVerificationMail(user);
    }

    public boolean sendPasswordResetMail(String email) {
        User user = repository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        String code = verificationService
                .issue(user.getId(), VerificationCodeType.PASSWORD_RESET, this.passwordResetValidity);

        return verificationMailService.sendPasswordResetMail(user, code);
    }

    public boolean resetPassword(ResetPasswordReq resetPasswordReq) {
        verificationService.check(resetPasswordReq.code(), VerificationCodeType.PASSWORD_RESET)
                .flatMap(repository::findById)
                .ifPresentOrElse(user -> {
                    user.setPassword(passwordEncoder.encode(resetPasswordReq.newPassword()));
                    repository.save(user);
                    verificationService.delete(resetPasswordReq.code());
                }, () -> {
                    throw new VerificationException(
                            "Invalid password reset code", "Ungültiger Passwort-Zurücksetzungs-Code"
                    );
                });
        return true;
    }
}

package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.web.VerifyEmailReq;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.verification.VerificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Service
public class EmailVerificationService {
    private final UserRepository repository;
    private final UserResponseBuilder responses;
    private final AuthService authService;
    private final VerificationService verificationService;
    private final VerificationMailService mails;
    private final TransactionTemplate transaction;
    private final int validMinutes;
    private final Logger logger = LoggerFactory.getLogger(EmailVerificationService.class);

    public EmailVerificationService(
            UserRepository repository,
            UserResponseBuilder responses,
            AuthService authService,
            VerificationService verificationService,
            VerificationMailService mails,
            TransactionTemplate transaction,
            @Value("${beticon.verification.email.validity}") int validMinutes
    ) {
        this.repository = repository;
        this.responses = responses;
        this.authService = authService;
        this.verificationService = verificationService;
        this.mails = mails;
        this.transaction = transaction;
        this.validMinutes = validMinutes;
    }

    @Transactional
    public UserRes confirm(VerifyEmailReq req) {
        return verificationService.check(req.code(), VerificationCodeType.EMAIL)
                .flatMap(repository::findById)
                .map(user -> {
                    user.setEmailVerifiedAt(LocalDateTime.now());
                    repository.save(user);
                    verificationService.delete(req.code());
                    return responses.toDto(user);
                })
                .orElseThrow(
                        () -> new VerificationException("Invalid verification code", "Ungültiger Verifizierungscode")
                );
    }

    public boolean sendTo(String userId) {
        return issueAndMail(repository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId)));
    }

    public boolean resendToLoggedInUser() {
        User user = authService.getLoggedInUserId().flatMap(repository::findById)
                .orElseThrow(NotLoggedInException::new);
        if (user.isEmailConfirmed()) {
            logger.info("Not sending verification email to {} because email is already verified", user.getUsername());
            return false;
        }
        return issueAndMail(user);
    }

    private boolean issueAndMail(User user) {
        return transaction.execute(status -> {
            String code = verificationService.issue(user.getId(), VerificationCodeType.EMAIL, validMinutes);
            boolean sent = mails.sendEmailVerificationMail(user, code);
            if (!sent) {
                status.setRollbackOnly();
            }
            return sent;
        });
    }
}

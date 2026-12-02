package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.user.web.ResetPasswordReq;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.verification.VerificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PasswordResetService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final VerificationService verificationService;
    private final VerificationMailService mails;
    private final TransactionTemplate transaction;
    private final int validMinutes;

    public PasswordResetService(
            UserRepository repository,
            PasswordEncoder passwordEncoder,
            VerificationService verificationService,
            VerificationMailService mails,
            TransactionTemplate transaction,
            @Value("${beticon.verification.password_reset.validity}") int validMinutes
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.verificationService = verificationService;
        this.mails = mails;
        this.transaction = transaction;
        this.validMinutes = validMinutes;
    }

    public boolean sendLink(String email) {
        User user = repository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        return transaction.execute(status -> {
            String code = verificationService.issue(user.getId(), VerificationCodeType.PASSWORD_RESET, validMinutes);
            boolean sent = mails.sendPasswordResetMail(user, code);
            if (!sent) {
                status.setRollbackOnly();
            }
            return sent;
        });
    }

    @Transactional
    public boolean reset(ResetPasswordReq req) {
        User user = verificationService.check(req.code(), VerificationCodeType.PASSWORD_RESET)
                .flatMap(repository::findById)
                .orElseThrow(
                        () -> new VerificationException(
                                "Invalid password reset code", "Ungültiger Passwort-Zurücksetzungs-Code"
                        )
                );
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        repository.save(user);
        verificationService.delete(req.code());
        return true;
    }
}

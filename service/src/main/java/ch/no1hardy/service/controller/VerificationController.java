package ch.no1hardy.service.controller;

import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.service.UserService;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
public class VerificationController {
    private final UserService service;
    private final Logger logger = LoggerFactory.getLogger(VerificationController.class);

    @PostMapping("/user/confirm")
    public UserRes confirmEmail(@RequestBody VerifyEmailReq verifyEmailReq) {
        logger.info("POST /user/confirm");
        return this.service.verifyEmail(verifyEmailReq);
    }

    @PutMapping("/user/resend-verification")
    public boolean resendVerificationEmail() {
        logger.info("PUT /user/resend-verification");
        return this.service.sendEmailVerificationMail();
    }

    @PutMapping("/user/password-reset/request-link")
    public boolean requestPasswordResetLink(@RequestParam String email) {
        logger.info("PUT /user/password-reset/request-link");
        return this.service.sendPasswordResetMail(email);
    }

    @PutMapping("/user/password-reset")
    public boolean resetPassword(@RequestBody ResetPasswordReq resetPasswordReq) {
        logger.info("PUT /user/password-reset");
        return this.service.resetPassword(resetPasswordReq);
    }
}

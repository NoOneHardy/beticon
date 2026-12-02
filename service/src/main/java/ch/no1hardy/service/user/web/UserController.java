package ch.no1hardy.service.user.web;

import ch.no1hardy.service.user.service.EmailVerificationService;
import ch.no1hardy.service.user.service.PasswordResetService;
import ch.no1hardy.service.user.service.ProfileService;
import ch.no1hardy.service.user.service.SignupService;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@AllArgsConstructor
public class UserController {
    private final ProfileService profileService;
    private final SignupService signupService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordResetService passwordResetService;
    private final Logger logger = LoggerFactory.getLogger(UserController.class);

    @GetMapping("/user")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserRes> list() {
        logger.info("GET /user");
        return profileService.list();
    }

    @GetMapping("/user/check")
    public CheckRes check(
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "email", required = false) String email
    ) {
        logger.info("GET /user/check?username={}&email={}", username, email);
        return signupService.check(username, email);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/user/all")
    public List<UserRes> listAll() {
        logger.info("GET /user/all");
        return profileService.listAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/user/{id}")
    public UserRes get(@PathVariable String id) {
        logger.info("GET /user/{}", id);
        return profileService.get(id);
    }

    @GetMapping("/me")
    public UserRes get() {
        logger.info("GET /me");
        return profileService.getCurrentUser();
    }

    @PostMapping("/signup")
    public UserRes create(@RequestBody UserReq dto) {
        logger.info("POST /user");
        return signupService.create(dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/user/{id}")
    public UserRes update(@PathVariable String id, @RequestBody UserReq dto) {
        logger.info("PUT /user/{}", id);
        return profileService.update(id, dto);
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping("/user/me")
    public UserRes update(@RequestBody UserReq dto) {
        logger.info("PUT /me");
        return profileService.update(dto);
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping("/me/avatar")
    public UserRes updateAvatar(@RequestParam("file") MultipartFile avatar) {
        logger.info("PUT /me/avatar");
        return profileService.updateAvatar(avatar);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/user/{id}")
    public UserRes delete(@PathVariable String id) {
        logger.info("DELETE /user/{}", id);
        return profileService.delete(id);
    }

    @PostMapping("/user/confirm")
    public UserRes confirmEmail(@RequestBody VerifyEmailReq req) {
        logger.info("POST /user/confirm");
        return emailVerificationService.confirm(req);
    }

    @PutMapping("/user/resend-verification")
    public boolean resendVerificationEmail() {
        logger.info("PUT /user/resend-verification");
        return emailVerificationService.resendToLoggedInUser();
    }

    @PutMapping("/user/password-reset/request-link")
    public boolean requestPasswordResetLink(@RequestParam String email) {
        logger.info("PUT /user/password-reset/request-link");
        return passwordResetService.sendLink(email);
    }

    @PutMapping("/user/password-reset")
    public boolean resetPassword(@RequestBody ResetPasswordReq req) {
        logger.info("PUT /user/password-reset");
        return passwordResetService.reset(req);
    }
}

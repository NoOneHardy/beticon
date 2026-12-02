package ch.no1hardy.service.service;

import ch.no1hardy.service.shared.helper.TestUtils;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.verification.VerificationCodeType;
import ch.no1hardy.service.verification.VerificationException;
import ch.no1hardy.service.verification.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
public class UserServiceTest {
    @Autowired
    private UserService service;

    @MockitoSpyBean
    private UserRepository repository;

    @MockitoBean
    private VerificationService verificationService;

    @MockitoSpyBean
    private VerificationMailService verificationMailService;

    @BeforeEach
    void beforeEach() {
        repository.deleteAll();
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should verify email and return updated user")
    void verifyEmail01() {
        User user = new User();
        user.setId("user-1");
        Mockito.doReturn(user).when(repository).save(any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        when(verificationService.check("verify-code", VerificationCodeType.EMAIL)).thenReturn(Optional.of("user-1"));

        VerifyEmailReq req = new VerifyEmailReq("verify-code");

        TestUtils.checkTime(() -> {
            UserRes res = service.verifyEmail(req);
            assertEquals("user-1", res.id());
        }, user::getEmailVerifiedAt);
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should throw VerificationException when no code is found")
    void verifyEmail02() {
        try {
            User user = new User();
            user.setId("user-1");
            when(repository.findById("user-1")).thenReturn(Optional.of(user));

            service.verifyEmail(new VerifyEmailReq("invalid-code"));
        } catch (Exception e) {
            assertEquals(VerificationException.class, e.getClass());
            assertEquals("Invalid verification code", e.getMessage());
        }
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should delete verification code after confirming email")
    void verifyEmail03() {
        User user = new User();
        user.setId("user-1");
        Mockito.doReturn(user).when(repository).save(any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        when(verificationService.check("verify-code", VerificationCodeType.EMAIL)).thenReturn(Optional.of("user-1"));

        VerifyEmailReq req = new VerifyEmailReq("verify-code");
        service.verifyEmail(req);
        Mockito.verify(verificationService, Mockito.times(1)).delete("verify-code");
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should throw VerificationException if code is invalid")
    void verifyEmail04() {
        try {
            User user = new User();
            user.setId("user-1");
            when(repository.findById("user-1")).thenReturn(Optional.of(user));

            when(verificationService.check("verify-code", VerificationCodeType.EMAIL))
                    .thenReturn(Optional.of("user-1"));

            VerifyEmailReq req = new VerifyEmailReq("ABC1234");
            service.verifyEmail(req);
        } catch (Exception e) {
            assertEquals(VerificationException.class, e.getClass());
            assertEquals("Invalid verification code", e.getMessage());
        }
    }

    @Test
    @DisplayName("sendPasswordResetMail(String) - should send password reset mail to user")
    void sendPasswordResetMail01() {
        User user = new User();
        user.setId("user-1");
        user.setEmail("silas@test.ch");

        Mockito.doReturn(Optional.of(user)).when(repository).findByEmail("silas@test.ch");
        when(verificationService.issue("user-1", VerificationCodeType.PASSWORD_RESET, 10)).thenReturn("reset-code");
        Mockito.doReturn(true).when(verificationMailService)
                .sendPasswordResetMail(user, "reset-code");

        boolean result = service.sendPasswordResetMail("silas@test.ch");
        assertTrue(result);
        Mockito.verify(verificationMailService, Mockito.times(1))
                .sendPasswordResetMail(user, "reset-code");
        Mockito.verify(verificationService, Mockito.times(1))
                .issue("user-1", VerificationCodeType.PASSWORD_RESET, 10);
    }

    @Test
    @DisplayName("sendPasswordResetMail(String) - should throw exception when email is not found")
    void sendPasswordResetMail02() {
        Mockito.doReturn(Optional.empty()).when(repository).findByEmail("silas@test.ch");

        UserNotFoundException e = assertThrows(
                UserNotFoundException.class, () -> service.sendPasswordResetMail("silas@test.ch")
        );
        assertEquals("User ('silas@test.ch') not found.", e.getMessage());
    }

    @Test
    @DisplayName("resetPassword(ResetPasswordReq) - should reset password with valid code")
    void resetPassword01() {
        User user = new User();
        user.setId("user-1");
        user.setEmail("silas@test.ch");
        user.setPassword("oldhashedpassword");

        Mockito.doReturn(user).when(repository).save(any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        when(verificationService.check("reset-code", VerificationCodeType.PASSWORD_RESET))
                .thenReturn(Optional.of("user-1"));

        boolean result = service.resetPassword(new ResetPasswordReq("reset-code", "newsecurepassword"));

        assertTrue(result);
        Mockito.verify(repository, Mockito.times(1)).save(any());
        assertNotEquals("oldhashedpassword", user.getPassword());
        assertNotEquals("newsecurepassword", user.getPassword());
        Mockito.verify(verificationService, Mockito.times(1)).delete("reset-code");
    }

    @Test
    @DisplayName("resetPassword(ResetPasswordReq) - throw VerificationException with invalid code")
    void resetPassword02() {
        User user = new User();
        user.setId("user-1");
        user.setEmail("silas@test.ch");
        user.setPassword("oldhashedpassword");

        Mockito.doReturn(user).when(repository).save(any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        when(verificationService.check("reset-code", VerificationCodeType.PASSWORD_RESET))
                .thenReturn(Optional.of("user-1"));

        VerificationException e = assertThrows(
                VerificationException.class,
                () -> service.resetPassword(new ResetPasswordReq("ABCDEF", "newsecurepassword"))
        );

        assertEquals("Invalid password reset code", e.getMessage());
        Mockito.verify(repository, Mockito.times(0)).save(any());
        assertEquals("oldhashedpassword", user.getPassword());
        Mockito.verify(verificationService, Mockito.times(0)).delete(any());
    }
}

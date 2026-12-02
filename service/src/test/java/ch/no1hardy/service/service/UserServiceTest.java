package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.shared.helper.TestUtils;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.exception.user.UserNotFoundException;
import ch.no1hardy.service.exception.verification.VerificationException;
import ch.no1hardy.service.front.user.CheckRes;
import ch.no1hardy.service.front.user.UserReq;
import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.front.verification.ResetPasswordReq;
import ch.no1hardy.service.front.verification.VerifyEmailReq;
import ch.no1hardy.service.model.group.GroupRepository;
import ch.no1hardy.service.model.user.Role;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserRepository;
import ch.no1hardy.service.model.verification.VerificationCode;
import ch.no1hardy.service.model.verification.VerificationCodeRepository;
import ch.no1hardy.service.model.verification.VerificationCodeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
public class UserServiceTest {
    @Autowired
    private UserService service;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private UserRepository repository;

    @MockitoBean
    private GroupRepository groupRepository;

    @MockitoBean
    private AuthService authService;

    @MockitoSpyBean
    private VerificationCodeRepository verificationCodeRepository;

    @MockitoSpyBean
    private MailService mailService;

    @BeforeEach
    void beforeEach() {
        verificationCodeRepository.deleteAll();
        repository.deleteAll();
    }

    @Test
    @DisplayName("should create")
    void contextLoads() {
        assertNotNull(service);
    }

    @Test
    @DisplayName("listAll() - should return all users including deleted ones")
    void listAll01() {
        User user1 = new User();
        user1.setUsername("No1Hardy");
        User user2 = new User();
        user2.setUsername("NoOneHardy");
        user2.setDeletedAt(LocalDateTime.now());

        when(repository.findAll()).thenReturn(List.of(user1, user2));
        List<UserRes> users = service.listAll();
        assertNotNull(users);
        assertEquals(2, users.size());
        assertEquals("No1Hardy", users.getFirst().username());
        assertEquals("NoOneHardy", users.get(1).username());
        assertInstanceOf(UserRes.class, users.getFirst());
        assertInstanceOf(UserRes.class, users.get(1));
    }

    @Test
    @DisplayName("list() - should return only active users")
    void list01() {
        User user1 = new User();
        user1.setUsername("No1Hardy");
        User user2 = new User();
        user2.setUsername("NoOneHardy");
        user2.setDeletedAt(LocalDateTime.now());

        when(repository.findAll()).thenReturn(List.of(user1, user2));

        List<UserRes> users = service.list();
        assertNotNull(users);
        assertEquals(1, users.size());
        assertEquals("No1Hardy", users.getFirst().username());
        assertInstanceOf(UserRes.class, users.getFirst());
    }

    @Test
    @DisplayName("check(String, String) - should check if username and email are available")
    void check01() {
        User user1 = new User();
        user1.setUsername("No1Hardy");
        user1.setEmail("no1hardy@no1hardy.ch");

        when(repository.findByUsername("No1Hardy")).thenReturn(Optional.of(user1));
        when(repository.findByEmail("no1hardy@no1hardy.ch")).thenReturn(Optional.of(user1));

        // Username without email
        CheckRes usernameWithoutEmail = service.check("No1Hardy", null);
        assertNotNull(usernameWithoutEmail);
        assertFalse(usernameWithoutEmail.isUsernameAvailable());
        assertTrue(usernameWithoutEmail.isEmailAvailable());

        // Email without username
        CheckRes emailWithoutUsername = service.check(null, "no1hardy@no1hardy.ch");
        assertNotNull(emailWithoutUsername);
        assertTrue(emailWithoutUsername.isUsernameAvailable());
        assertFalse(emailWithoutUsername.isEmailAvailable());

        // Email with username
        CheckRes emailWithUsername = service.check("No1Hardy", "no1hardy@no1hardy.ch");
        assertNotNull(emailWithUsername);
        assertFalse(emailWithUsername.isUsernameAvailable());
        assertFalse(emailWithUsername.isEmailAvailable());

        CheckRes emailWithUsernameAvailable = service.check("NoOneHardy", "noonehardy@no1hardy.ch");
        assertNotNull(emailWithUsernameAvailable);
        assertTrue(emailWithUsernameAvailable.isUsernameAvailable());
        assertTrue(emailWithUsernameAvailable.isEmailAvailable());
    }

    @Test
    @DisplayName("isUsernameAvailable() - should return false if username is not available")
    void isUsernameAvailable01() {
        User user = new User();
        user.setUsername("No1Hardy");

        when(repository.findByUsername("No1Hardy")).thenReturn(Optional.of(user));

        assertFalse(service.isUsernameAvailable("No1Hardy"));
    }

    @Test
    @DisplayName("isUsernameAvailable() - should return true if username is available")
    void isUsernameAvailable02() {
        assertTrue(service.isUsernameAvailable("NoOneHardy"));
    }

    @Test
    @DisplayName("isUsernameAvailable() - should ignore inactive users")
    void isUsernameAvailable03() {
        User user = new User();
        user.setUsername("No1Hardy");
        user.setDeletedAt(LocalDateTime.now());

        when(repository.findByUsername("No1Hardy")).thenReturn(Optional.of(user));

        assertTrue(service.isUsernameAvailable("No1Hardy"));
    }

    @Test
    @DisplayName("isEmailAvailable() - should return false if username is not available")
    void isEmailAvailable01() {
        User user = new User();
        user.setEmail("no1hardy@no1hardy.ch");

        when(repository.findByEmail("no1hardy@no1hardy.ch")).thenReturn(Optional.of(user));

        assertFalse(service.isEmailAvailable("no1hardy@no1hardy.ch"));
    }

    @Test
    @DisplayName("isEmailAvailable() - should return true if username is available")
    void isEmailAvailable02() {
        assertTrue(service.isEmailAvailable("noonehardy@no1hardy.ch"));
    }

    @Test
    @DisplayName("isEmailAvailable() - should ignore inactive users")
    void isEmailAvailable03() {
        User user = new User();
        user.setEmail("no1hardy@no1hardy.ch");
        user.setDeletedAt(LocalDateTime.now());

        when(repository.findByEmail("no1hardy@no1hardy.ch")).thenReturn(Optional.of(user));

        assertTrue(service.isEmailAvailable("no1hardy@no1hardy.ch"));
    }

    @Test
    @DisplayName("UserRes create(UserReq) - should create new user")
    void create01() {
        UserReq dto = new UserReq("No1Hardy", "securepassword", "no1hardy@test.ch", "Silas", "Hardy", null, null);

        UserRes response = service.create(dto);
        assertNotNull(response);
        assertNotNull(response.id());
        assertEquals("No1Hardy", response.username());
        assertEquals("no1hardy@test.ch", response.email());
        assertEquals("Silas", response.firstname());
        assertEquals("Hardy", response.lastname());

        Mockito.verify(repository, Mockito.times(1)).save(ArgumentMatchers.any(User.class));
    }

    @Test
    @DisplayName("UserRes create(UserReq) - should hash password")
    void create02() {
        UserReq dto = new UserReq("No1Hardy", "securepassword", "no1hardy@test.ch", "Silas", "Hardy", null, null);

        UserRes response = service.create(dto);
        assertNotNull(response);
        assertNotNull(response.id());
        assertEquals("No1Hardy", response.username());
        assertEquals("no1hardy@test.ch", response.email());
        assertEquals("Silas", response.firstname());
        assertEquals("Hardy", response.lastname());

        repository.findById(response.id())
                .ifPresentOrElse(
                        user -> assertNotEquals("securepassword", user.getPassword()),
                        () -> fail("UserRes create(UserReq) - should hash password")
                );
    }

    @Test
    @DisplayName("UserRes create(UserReq) - should send verification email")
    void create03() {
        UserReq dto = new UserReq("No1Hardy", "securepassword", "silas@test.ch", "Silas", "Hardy", null, null);

        UserRes response = service.create(dto);
        assertNotNull(response);
        Mockito.verify(mailService, Mockito.times(1))
                .sendEmailVerificationMail(
                        ArgumentMatchers.any(User.class), ArgumentMatchers.any(VerificationCode.class)
                );
    }

    @Test
    @DisplayName("UserRes update(String, UserReq) - should update user information")
    void update01() {
        UserReq dto = new UserReq(
                "No1HardyUpdated",
                "newsecurepassword",
                "silas@test-update.ch",
                "SilasUpdated",
                "HardyUpdated",
                null,
                null
        );

        User existingUser = new User();
        existingUser.setId("user-id-123");
        existingUser.setUsername("No1Hardy");
        existingUser.setEmail("silas@test.ch");
        existingUser.setFirstname("Silas");
        existingUser.setLastname("Hardy");
        existingUser.setPassword("oldhashedpassword");

        Mockito.doReturn(existingUser).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(existingUser)).when(repository).findById("user-id-123");
        service.update("user-id-123", dto);

        assertEquals("No1HardyUpdated", existingUser.getUsername());
        // TODO: Expect "silas@test-update.ch" after implementing email change verification
        assertEquals("silas@test.ch", existingUser.getEmail());
        assertEquals("SilasUpdated", existingUser.getFirstname());
        assertEquals("HardyUpdated", existingUser.getLastname());
        assertNotEquals("oldhashedpassword", existingUser.getPassword());
    }

    @Test
    @DisplayName("UserRes update(String, UserReq) - should store the hashed new password of a password change")
    void updatePasswordChange() {
        UserReq dto = new UserReq(
                null,
                null,
                null,
                null,
                null,
                null,
                new UserReq.PasswordChange("newsecurepassword", "oldpassword")
        );

        User existingUser = new User();
        existingUser.setId("user-id-123");
        existingUser.setEmail("silas@test.ch");
        existingUser.setPassword(passwordEncoder.encode("oldpassword"));

        Mockito.doReturn(existingUser).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(existingUser)).when(repository).findById("user-id-123");

        service.update("user-id-123", dto);

        assertTrue(passwordEncoder.matches("newsecurepassword", existingUser.getPassword()));
    }

    @Test
    @DisplayName("UserRes update(String, UserReq) - should ignore ommitted properties")
    void update02() {
        UserReq dto = new UserReq("No1HardyUpdated", null, null, null, null, null, null);

        User existingUser = new User();
        existingUser.setId("user-id-123");
        existingUser.setUsername("No1Hardy");
        existingUser.setEmail("silas@test.ch");
        existingUser.setFirstname("Silas");
        existingUser.setLastname("Hardy");
        existingUser.setPassword("oldhashedpassword");

        Mockito.doReturn(existingUser).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(existingUser)).when(repository).findById("user-id-123");

        service.update("user-id-123", dto);

        assertEquals("No1HardyUpdated", existingUser.getUsername());
        assertEquals("silas@test.ch", existingUser.getEmail());
        assertEquals("Silas", existingUser.getFirstname());
        assertEquals("Hardy", existingUser.getLastname());
        assertEquals("oldhashedpassword", existingUser.getPassword());
    }

    @Test
    @DisplayName("UserRes update(UserReq) - should update the currently logged-in user")
    void update03() {
        UserReq dto = new UserReq(
                "No1HardyUpdated",
                "newsecurepassword",
                "silas@test-update.ch",
                "SilasUpdated",
                "HardyUpdated",
                null,
                null
        );

        User loggedInUser = new User();
        loggedInUser.setId("user-id-123");
        loggedInUser.setUsername("No1Hardy");
        loggedInUser.setEmail("silas@test.ch");
        loggedInUser.setFirstname("Silas");
        loggedInUser.setLastname("Hardy");
        loggedInUser.setPassword("oldhashedpassword");

        SecurityHelper.mockUserLogin(authService, loggedInUser.getId());
        Mockito.doReturn(loggedInUser).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(loggedInUser)).when(repository).findById("user-id-123");

        UserRes res = service.update(dto);

        assertNotNull(res);
        assertEquals("user-id-123", res.id());
        assertEquals("No1HardyUpdated", loggedInUser.getUsername());
        // TODO: Re-enable email update assertion after implementing email change verification
        // assertEquals("silas@test-update.ch", loggedInUser.getEmail());
        assertEquals("SilasUpdated", loggedInUser.getFirstname());
        assertEquals("HardyUpdated", loggedInUser.getLastname());
        assertNotEquals("oldhashedpassword", loggedInUser.getPassword());
    }

    @Test
    @DisplayName("UserRes update(UserReq) - should throw NotLoggedInException when no user is logged in")
    void update04() {
        SecurityHelper.mockNoLogin(authService);

        UserReq dto = new UserReq("No1HardyUpdated", null, null, null, null, null, null);

        assertThrows(NotLoggedInException.class, () -> service.update(dto));
        Mockito.verify(repository, Mockito.never()).save(ArgumentMatchers.any());
    }

    @Test
    @DisplayName("UserRes update(UserReq) - should never target another user than the logged-in one")
    void update05() {
        User loggedInUser = new User();
        loggedInUser.setId("user-self");
        loggedInUser.setUsername("LoggedInUser");
        loggedInUser.setEmail("self@test.ch");
        loggedInUser.setFirstname("Self");
        loggedInUser.setLastname("User");
        loggedInUser.setPassword("self-hashed-password");

        User otherUser = new User();
        otherUser.setId("user-other");
        otherUser.setUsername("OtherUser");
        otherUser.setEmail("other@test.ch");
        otherUser.setFirstname("Other");
        otherUser.setLastname("User");
        otherUser.setPassword("other-hashed-password");

        SecurityHelper.mockUserLogin(authService, loggedInUser.getId());
        Mockito.doReturn(Optional.of(loggedInUser)).when(repository).findById("user-self");
        Mockito.doReturn(Optional.of(otherUser)).when(repository).findById("user-other");
        Mockito.doAnswer(invocation -> invocation.getArgument(0)).when(repository)
                .save(ArgumentMatchers.any(User.class));

        UserReq dto = new UserReq("HackedName", null, null, "Hacked", "Hacker", null, null);

        UserRes res = service.update(dto);

        assertEquals("user-self", res.id());
        assertEquals("HackedName", loggedInUser.getUsername());
        assertEquals("OtherUser", otherUser.getUsername());
        assertEquals("Other", otherUser.getFirstname());
        assertEquals("User", otherUser.getLastname());
        assertEquals("other-hashed-password", otherUser.getPassword());

        Mockito.verify(repository, Mockito.never()).findById("user-other");
        Mockito.verify(repository, Mockito.never()).save(otherUser);
    }

    @Test
    @DisplayName("UserRes getCurrentUser() - should return current user")
    void getCurrentUser01() {
        User user = new User();
        user.setId("user-id-123");

        SecurityHelper.mockUserLogin(authService, user.getId());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-id-123");

        UserRes currentUser = service.getCurrentUser();
        assertNotNull(currentUser);
        assertEquals("user-id-123", currentUser.id());
        assertInstanceOf(UserRes.class, currentUser);
    }

    @Test
    @DisplayName("UserRes getCurrentUser() - should return empty UserRes when no user is logged in")
    void getCurrentUser02() {
        SecurityHelper.mockNoLogin(authService);
        UserRes currentUser = service.getCurrentUser();
        assertNotNull(currentUser);
        assertNull(currentUser.id());
        assertInstanceOf(UserRes.class, currentUser);
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should verify email and return updated user")
    void verifyEmail01() {
        User user = new User();
        user.setId("user-1");
        Mockito.doReturn(user).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        VerificationCode code = user.createVerificationCode(VerificationCodeType.EMAIL, 10);
        when(verificationCodeRepository.findByCode(code.getCode())).thenReturn(Optional.of(code));

        VerifyEmailReq req = new VerifyEmailReq(code.getCode());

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
        Mockito.doReturn(user).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        VerificationCode code = user.createVerificationCode(VerificationCodeType.EMAIL, 10);
        when(verificationCodeRepository.findByCode(code.getCode())).thenReturn(Optional.of(code));

        VerifyEmailReq req = new VerifyEmailReq(code.getCode());
        service.verifyEmail(req);
        Mockito.verify(verificationCodeRepository, Mockito.times(1)).delete(code);
    }

    @Test
    @DisplayName("verifyEmail(VerifyEmailReq) - should throw VerificationException if code is invalid")
    void verifyEmail04() {
        try {
            User user = new User();
            user.setId("user-1");
            when(repository.findById("user-1")).thenReturn(Optional.of(user));

            VerificationCode code = user.createVerificationCode(VerificationCodeType.EMAIL, 10);
            when(verificationCodeRepository.findByCode(code.getCode())).thenReturn(Optional.of(code));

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

        VerificationCode code = user.createVerificationCode(VerificationCodeType.PASSWORD_RESET, 10);

        Mockito.doReturn(Optional.of(user)).when(repository).findByEmail("silas@test.ch");
        Mockito.doReturn(code).when(verificationCodeRepository).save(Mockito.any());
        Mockito.doReturn(true).when(mailService)
                .sendPasswordResetMail(ArgumentMatchers.eq(user), ArgumentMatchers.any(VerificationCode.class));

        boolean result = service.sendPasswordResetMail("silas@test.ch");
        assertTrue(result);
        Mockito.verify(mailService, Mockito.times(1))
                .sendPasswordResetMail(ArgumentMatchers.eq(user), ArgumentMatchers.any(VerificationCode.class));
        Mockito.verify(verificationCodeRepository, Mockito.times(1))
                .save(ArgumentMatchers.any(VerificationCode.class));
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

        Mockito.doReturn(user).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        VerificationCode code = user.createVerificationCode(VerificationCodeType.PASSWORD_RESET, 10);
        Mockito.doReturn(Optional.of(code)).when(verificationCodeRepository).findByCode(code.getCode());
        Mockito.doNothing().when(verificationCodeRepository).delete(code);

        boolean result = service.resetPassword(new ResetPasswordReq(code.getCode(), "newsecurepassword"));

        assertTrue(result);
        Mockito.verify(repository, Mockito.times(1)).save(ArgumentMatchers.any());
        assertNotEquals("oldhashedpassword", user.getPassword());
        assertNotEquals("newsecurepassword", user.getPassword());
        Mockito.verify(verificationCodeRepository, Mockito.times(1)).delete(ArgumentMatchers.any());
    }

    @Test
    @DisplayName("getCredentials(String) - should return the id, password hash and role of the user")
    void getCredentials01() {
        User user = new User();
        user.setId("user-1");
        user.setPassword("hash");
        user.setRole(Role.ADMIN);
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        assertEquals(new Credentials("user-1", "hash", "ADMIN"), service.getCredentials("user-1"));
    }

    @Test
    @DisplayName("getCredentials(String) - should throw UserNotFoundException for an unknown id")
    void getCredentials02() {
        assertThrows(UserNotFoundException.class, () -> service.getCredentials("unknown"));
    }

    @Test
    @DisplayName("findCredentialsByUsername(String) - should return the credentials of the user with that username")
    void findCredentialsByUsername01() {
        User user = new User();
        user.setId("user-1");
        user.setPassword("hash");
        Mockito.doReturn(Optional.of(user)).when(repository).findByUsername("No1Hardy");

        assertEquals(
                Optional.of(new Credentials("user-1", "hash", "USER")), service.findCredentialsByUsername("No1Hardy")
        );
    }

    @Test
    @DisplayName("findCredentialsByUsername(String) - should return empty for an unknown username")
    void findCredentialsByUsername02() {
        assertTrue(service.findCredentialsByUsername("Nobody").isEmpty());
    }

    @Test
    @DisplayName("beforeLogin() - should delete expired verification codes and keep valid ones")
    void beforeLogin01() {
        VerificationCode expired = new User().createVerificationCode(VerificationCodeType.EMAIL, -1);
        VerificationCode valid = new User().createVerificationCode(VerificationCodeType.EMAIL, 10);
        Mockito.doReturn(List.of(expired, valid)).when(verificationCodeRepository).findAll();
        Mockito.doNothing().when(verificationCodeRepository).delete(ArgumentMatchers.any());

        service.beforeLogin();

        verify(verificationCodeRepository).delete(expired);
        Mockito.verify(verificationCodeRepository, Mockito.never()).delete(valid);
    }

    @Test
    @DisplayName("beforeLogin() - should delete no code when deleting one of them fails")
    void beforeLogin02() {
        VerificationCode first = saveExpiredCode("first");
        VerificationCode second = saveExpiredCode("second");
        Mockito.doThrow(new IllegalStateException("delete failed")).when(verificationCodeRepository)
                .delete(ArgumentMatchers.argThat(code -> code != null && code.getId().equals(second.getId())));

        assertThrows(IllegalStateException.class, () -> service.beforeLogin());

        assertTrue(verificationCodeRepository.findById(first.getId()).isPresent());
        assertTrue(verificationCodeRepository.findById(second.getId()).isPresent());
    }

    private VerificationCode saveExpiredCode(String name) {
        User user = new User();
        user.setUsername(name);
        user.setPassword("hash");
        user.setEmail(name + "@test.ch");
        user.setFirstname("First");
        user.setLastname("Last");
        repository.save(user);
        return verificationCodeRepository.save(user.createVerificationCode(VerificationCodeType.EMAIL, -1));
    }

    @Test
    @DisplayName("buildLoginResponse(String) - should return the user as DTO")
    void buildLoginResponse01() {
        User user = new User();
        user.setId("user-1");
        user.setUsername("No1Hardy");
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        UserRes res = service.buildLoginResponse("user-1");

        assertEquals("user-1", res.id());
        assertEquals("No1Hardy", res.username());
    }

    @Test
    @DisplayName("resetPassword(ResetPasswordReq) - throw VerificationException with invalid code")
    void resetPassword02() {
        User user = new User();
        user.setId("user-1");
        user.setEmail("silas@test.ch");
        user.setPassword("oldhashedpassword");

        Mockito.doReturn(user).when(repository).save(ArgumentMatchers.any());
        Mockito.doReturn(Optional.of(user)).when(repository).findById("user-1");

        VerificationCode code = user.createVerificationCode(VerificationCodeType.PASSWORD_RESET, 10);
        Mockito.doReturn(Optional.of(code)).when(verificationCodeRepository).findByCode(code.getCode());
        Mockito.doNothing().when(verificationCodeRepository).delete(code);

        VerificationException e = assertThrows(
                VerificationException.class,
                () -> service.resetPassword(new ResetPasswordReq("ABCDEF", "newsecurepassword"))
        );

        assertEquals("Invalid password reset code", e.getMessage());
        Mockito.verify(repository, Mockito.times(0)).save(ArgumentMatchers.any());
        assertEquals("oldhashedpassword", user.getPassword());
        Mockito.verify(verificationCodeRepository, Mockito.times(0)).delete(ArgumentMatchers.any());
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.exception.user.UserNotFoundException;
import ch.no1hardy.service.exception.user.UserValidationException;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.front.user.CheckRes;
import ch.no1hardy.service.front.user.UserReq;
import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.storage.StorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringBootTest
class UserFlowTest {
    @Autowired
    private UserService userService;
    @Autowired
    private AdminService adminService;
    @Autowired
    private LeaderboardService leaderboardService;
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private MailService mailService;
    @MockitoBean
    private StorageService storageService;

    @BeforeEach
    void insertUsers() {
        insertUser("me-me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me-me");
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "preference", "verification_code", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status)" +
                        " values (?, now(), now(), ?, 'First', 'Last', ?, ?, 0, 0)",
                id, id + "@example.com", passwordEncoder.encode("password of " + id), id
        );
    }

    private Map<String, Object> user(String id) {
        return jdbcTemplate.queryForMap("select * from `beticon-user` where id = ?", id);
    }

    private void set(String id, String assignment) {
        jdbcTemplate.update("update `beticon-user` set " + assignment + " where id = ?", id);
    }

    private int countUsers() {
        return jdbcTemplate.queryForObject("select count(*) from `beticon-user`", Integer.class);
    }

    private static UserReq signup(String username, String email) {
        return new UserReq(username, "secret-password", email, "New", "Comer", "/ignored.png", null);
    }

    private static UserReq rename(String username) {
        return new UserReq(username, null, null, null, null, null, null);
    }

    private static UserReq changePassword(String current, String password) {
        return new UserReq(null, null, null, null, null, null, new UserReq.PasswordChange(password, current));
    }

    @Test
    @DisplayName("create(UserReq) - should store the user with a hashed password and as a pending player")
    void storesSignup() {
        UserRes created = userService.create(signup("newcomer", "new@example.com"));

        assertThat(user(created.id()))
                .containsEntry("username", "newcomer")
                .containsEntry("email", "new@example.com")
                .containsEntry("firstname", "New")
                .containsEntry("lastname", "Comer")
                .containsEntry("avatar_url", null)
                .containsEntry("email_verified_at", null)
                .containsEntry("application_reviewed_at", null);
        assertThat(((Number) user(created.id()).get("role")).intValue()).isZero();
        assertThat(((Number) user(created.id()).get("user_application_status")).intValue()).isZero();
        assertThat(passwordEncoder.matches("secret-password", (String) user(created.id()).get("password"))).isTrue();
    }

    @Test
    @DisplayName("create(UserReq) - should mail the new user a stored code")
    void mailsCode() {
        UserRes created = userService.create(signup("newcomer", "new@example.com"));

        assertThat(
                jdbcTemplate.queryForList(
                        "select user_id from verification_code where type = 0", String.class
                )
        ).containsExactly(created.id());
        verify(mailService).sendMail(eq("new@example.com"), eq("Bestätige deine Emailadresse"), any());
    }

    @Test
    @DisplayName("create(UserReq) - should keep the user when the mail can't be sent")
    void keepsSignupWithoutMail() {
        when(mailService.sendMail(any(), any(), any())).thenReturn(false);

        UserRes created = userService.create(signup("newcomer", "new@example.com"));

        assertThat(user(created.id())).containsEntry("username", "newcomer");
    }

    @ParameterizedTest
    @CsvSource({
            "other, other@example.com, Email other@example.com is already taken",
            "other, new@example.com, Username other is already taken",
            "abc, other@example.com, Email other@example.com is already taken",
            "abc, no-email, username must be at least 5 characters long",
            "newcomer, no-email, Invalid email format",
            "newcomer, , User validation failed for field: email. Please check the input and try again."
    })
    @DisplayName("create(UserReq) - should reject taken values before invalid ones, and store nothing")
    void rejectsSignup(String username, String email, String message) {
        assertThatExceptionOfType(UserValidationException.class)
                .isThrownBy(() -> userService.create(signup(username, email)))
                .withMessage(message);

        assertThat(countUsers()).isEqualTo(2);
        verifyNoInteractions(mailService);
    }

    @Test
    @DisplayName("create(UserReq) - should reject a missing field before an invalid one")
    void rejectsMissingBeforeInvalid() {
        UserReq dto = new UserReq("abc", "secret-password", "new@example.com", "New", null, null, null);

        assertThatThrownBy(() -> userService.create(dto)).isInstanceOf(UserValidationException.class)
                .hasMessageContaining("field: lastname");
    }

    @ParameterizedTest
    @CsvSource({
            "new1, new@example.com, pw, a, b, username",
            "newcomer, no-email, pw, a, b, firstname",
            "newcomer, no-email, pw, New, b, lastname",
            "newcomer, @, pw, New, Comer, email",
            "newcomer, new@example.com, pw, New, Comer, password"
    })
    @DisplayName("create(UserReq) - should report the first invalid field")
    void reportsFirstInvalidField(
            String username, String email, String password, String firstname, String lastname, String field
    ) {
        UserReq dto = new UserReq(username, password, email, firstname, lastname, null, null);

        assertThatThrownBy(() -> userService.create(dto)).isInstanceOf(UserValidationException.class)
                .hasMessageStartingWith(field + " must be at least ");
    }

    @Test
    @DisplayName("create(UserReq) - should accept the username and email of a deleted user")
    void reusesValuesOfDeletedUser() {
        set("other", "deleted_at = now()");
        userService.create(signup("other", "other@example.com"));

        assertThat(countUsers()).isEqualTo(3);
    }

    @Test
    @DisplayName("check(String, String) - should tell which values an active user has")
    void checksAvailability() {
        assertThat(userService.check("other", "other@example.com")).isEqualTo(new CheckRes(false, false));
        assertThat(userService.check("other", null)).isEqualTo(new CheckRes(false, true));
        assertThat(userService.check(null, "other@example.com")).isEqualTo(new CheckRes(true, false));
        assertThat(userService.check("newcomer", "new@example.com")).isEqualTo(new CheckRes(true, true));

        set("other", "deleted_at = now()");
        assertThat(userService.check("other", "other@example.com")).isEqualTo(new CheckRes(true, true));
    }

    @Test
    @DisplayName("update(UserReq) - should change only the logged-in user, and only the given fields")
    void updatesLoggedInUser() {
        Map<String, Object> other = user("other");
        Map<String, Object> before = user("me-me");

        UserRes res = userService.update(new UserReq("renamed", null, "new@example.com", "Neu", null, "/a.png", null));

        assertThat(res).extracting(UserRes::id, UserRes::username, UserRes::email, UserRes::firstname)
                .containsExactly("me-me", "renamed", "me-me@example.com", "Neu");
        assertThat(user("me-me"))
                .containsEntry("username", "renamed")
                .containsEntry("firstname", "Neu");
        for (String column : List.of("email", "lastname", "password", "avatar_url", "role", "email_verified_at")) {
            assertThat(user("me-me")).containsEntry(column, before.get(column));
        }
        assertThat(user("other")).isEqualTo(other);
    }

    @Test
    @DisplayName("update(UserReq) - should store a password sent without a change as it is")
    void storesPlainPassword() {
        userService.update(new UserReq(null, "new-password", null, null, null, null, null));

        assertThat(user("me-me")).containsEntry("password", "new-password");
    }

    @Test
    @DisplayName("update(UserReq) - should store the hash of a changed password, however short it is")
    void changesPassword() {
        userService.update(changePassword("password of me-me", "pw"));

        assertThat(passwordEncoder.matches("pw", (String) user("me-me").get("password"))).isTrue();
    }

    @Test
    @DisplayName("update(UserReq) - should change nothing when the current password is wrong")
    void rejectsWrongPassword() {
        Map<String, Object> before = user("me-me");

        assertThatThrownBy(() -> userService.update(changePassword("wrong", "new-password")))
                .isInstanceOf(UserValidationException.class).hasMessage("Current password is incorrect");

        assertThat(user("me-me")).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource({
            "me-me, Username me-me is already taken",
            "other, Username other is already taken",
            "abc, username must be at least 5 characters long"
    })
    @DisplayName("update(UserReq) - should reject a taken or invalid username, the user's own included")
    void rejectsUpdate(String username, String message) {
        Map<String, Object> before = user("me-me");

        assertThatThrownBy(() -> userService.update(rename(username)))
                .isInstanceOf(UserValidationException.class).hasMessage(message);

        assertThat(user("me-me")).isEqualTo(before);
    }

    @Test
    @DisplayName("update(String, UserReq) - should change the user with that id")
    void updatesOtherUser() {
        assertThat(userService.update("other", rename("renamed")).username()).isEqualTo("renamed");

        assertThat(user("other")).containsEntry("username", "renamed");
        assertThat(user("me-me")).containsEntry("username", "me-me");
    }

    @Test
    @DisplayName("update(String, UserReq) - should reject invalid values before an unknown user")
    void rejectsInvalidBeforeUnknown() {
        assertThatThrownBy(() -> userService.update("unknown", rename("abc")))
                .isInstanceOf(UserValidationException.class);
        assertThatThrownBy(() -> userService.update("unknown", rename("renamed")))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("updateAvatar(MultipartFile) - should store the file and its url")
    void storesAvatar() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});
        when(storageService.storeAvatar(file, "me-me")).thenReturn("/cdn/avatar.png");

        assertThat(userService.updateAvatar(file).avatarUrl()).isEqualTo("/cdn/avatar.png");

        assertThat(user("me-me")).containsEntry("avatar_url", "/cdn/avatar.png");
    }

    @Test
    @DisplayName("updates - should need a logged-in user who exists")
    void needsLogin() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});
        SecurityHelper.mockNoLogin(authService);
        assertThatThrownBy(() -> userService.update(rename("renamed"))).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> userService.updateAvatar(file)).isInstanceOf(NotLoggedInException.class);

        SecurityHelper.mockUserLogin(authService, "unknown");
        assertThatThrownBy(() -> userService.update(rename("renamed"))).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> userService.updateAvatar(file)).isInstanceOf(NotLoggedInException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    @DisplayName("getCurrentUser() - should answer with empty fields for a user who does not exist")
    void showsNoUnknownUser() {
        SecurityHelper.mockUserLogin(authService, "unknown");

        assertThat(userService.getCurrentUser())
                .isEqualTo(new UserRes(null, null, null, null, null, null, null, null, null, null, null, null));
    }

    @Test
    @DisplayName("delete(String) - should mark the user as deleted and free the username")
    void deletesUser() {
        userService.delete("other");

        assertThat(user("other").get("deleted_at")).isNotNull();
        assertThat(userService.list()).extracting(UserRes::id).containsExactly("me-me");
        assertThat(userService.listAll()).extracting(UserRes::id).containsExactlyInAnyOrder("me-me", "other");
        assertThat(userService.findCredentialsByUsername("other")).isEmpty();
        assertThat(userService.get("other").id()).isEqualTo("other");
    }

    @Test
    @DisplayName("credentials - should be found by id for deleted users too, and by username for active ones")
    void findsCredentials() {
        set("other", "role = 1, password = 'hash'");
        assertThat(userService.findCredentialsByUsername("other")).contains(new Credentials("other", "hash", "ADMIN"));

        set("other", "deleted_at = now()");
        assertThat(userService.getCredentials("other")).isEqualTo(new Credentials("other", "hash", "ADMIN"));
        assertThat(userService.findCredentialsByUsername("other")).isEmpty();
        assertThatThrownBy(() -> userService.getCredentials("unknown")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Application - should store the review and its time, and change both ways")
    void storesReview() {
        assertReview(() -> adminService.approveUser("other"), 1);
        assertReview(() -> adminService.denyUser("other"), 2);
        assertReview(() -> adminService.approveUser("other"), 1);
    }

    private void assertReview(Runnable review, int status) {
        review.run();

        Map<String, Object> other = user("other");
        assertThat(((Number) other.get("user_application_status")).intValue()).isEqualTo(status);
        assertThat(((java.sql.Timestamp) other.get("application_reviewed_at")).toLocalDateTime())
                .isCloseTo(LocalDateTime.now(), within(Duration.ofSeconds(30)));
    }

    @Test
    @DisplayName("Application - should keep the time of the first review when it is repeated")
    void keepsReviewTime() {
        set("other", "user_application_status = 2, application_reviewed_at = timestamp '2026-06-01 12:00:00'");
        Map<String, Object> before = user("other");
        adminService.denyUser("other");
        assertThat(user("other")).isEqualTo(before);

        set("other", "user_application_status = 1");
        before = user("other");
        adminService.approveUser("other");
        assertThat(user("other")).isEqualTo(before);
    }

    @Test
    @DisplayName("Application - should notify again, but store no review, when an approval has no time")
    void approvesWithoutReviewTime() {
        set("other", "user_application_status = 1");

        assertThat(adminService.approveUser("other").applicationReviewedAt()).isNull();

        assertThat(jdbcTemplate.queryForObject("select count(*) from notification", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("Application - should reject an unknown user")
    void rejectsReviewOfUnknownUser() {
        assertThatThrownBy(() -> adminService.approveUser("unknown")).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> adminService.denyUser("unknown")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Leaderboard - should rank only active, approved players with a verified email")
    void ranksPlayers() {
        set("me-me", "email_verified_at = now(), avatar_url = '/cdn/me.png'");
        adminService.approveUser("me-me");
        adminService.approveUser("other");

        assertThat(leaderboardService.getLeaderboard())
                .containsExactly(new RankingRes("me-me", "me-me", "/cdn/me.png", 0, 1, 1));
        assertThat(leaderboardService.getUserLeaderboard()).extracting(ranking -> ranking == null ? null : ranking.id())
                .containsExactly(null, "me-me", null);

        set("me-me", "deleted_at = now()");
        assertThat(leaderboardService.getLeaderboard()).isEmpty();
        assertThat(leaderboardService.getUserLeaderboard()).isEmpty();
    }

    @Test
    @DisplayName("Dashboard - should show whether the Application is approved, denied or not reviewed")
    void showsReview() {
        assertThat(dashboardService.getUserSummary().isConfirmed()).isNull();
        adminService.approveUser("me-me");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isTrue();
        adminService.denyUser("me-me");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isFalse();
        set("me-me", "application_reviewed_at = null");
        assertThat(dashboardService.getUserSummary().isConfirmed()).isNull();
    }

    @Test
    @DisplayName("Leaderboard and Dashboard - should need a logged-in user who exists")
    void needsLoginForRanking() {
        SecurityHelper.mockUserLogin(authService, "unknown");

        assertThatThrownBy(() -> leaderboardService.getUserLeaderboard()).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> dashboardService.getUserSummary()).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> dashboardService.getStatistics()).isInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("Home - should count the confirmed players")
    void countsPlayers() {
        assertThat(dashboardService.getParticipantsCount()).isZero();
        set("other", "email_verified_at = now()");
        adminService.approveUser("other");
        assertThat(dashboardService.getParticipantsCount()).isEqualTo(1);
    }
}

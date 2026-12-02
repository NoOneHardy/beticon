package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.UserModuleTestBase;
import ch.no1hardy.service.user.UserPoints;
import static org.assertj.core.api.Assertions.tuple;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.domain.UserValidationException;
import ch.no1hardy.service.user.web.UserReq;
import ch.no1hardy.service.user.web.UserRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

class ProfileServiceTest extends UserModuleTestBase {
    @Autowired
    private ProfileService profileService;

    private static UserReq rename(String username) {
        return new UserReq(username, null, null, null, null, null, null);
    }

    private static UserReq changePassword(String current, String password) {
        return new UserReq(null, null, null, null, null, null, new UserReq.PasswordChange(password, current));
    }

    @Test
    @DisplayName("update(UserReq) - should change only the logged-in user and the given fields, but no email without re-verification")
    void updatesLoggedInUser() {
        Map<String, Object> other = user("other");
        Map<String, Object> before = user("me-me");

        UserRes res = profileService
                .update(new UserReq("renamed", null, "new@example.com", "Neu", null, "/a.png", null));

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
        profileService.update(new UserReq(null, "new-password", null, null, null, null, null));

        assertThat(user("me-me")).containsEntry("password", "new-password");
    }

    @Test
    @DisplayName("update(UserReq) - should store the hash of a changed password, however short it is")
    void changesPassword() {
        profileService.update(changePassword("password of me-me", "pw"));

        assertThat(passwordEncoder.matches("pw", (String) user("me-me").get("password"))).isTrue();
    }

    @Test
    @DisplayName("update(UserReq) - should change nothing when the current password is wrong")
    void rejectsWrongPassword() {
        Map<String, Object> before = user("me-me");

        assertThatThrownBy(() -> profileService.update(changePassword("wrong", "new-password")))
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

        assertThatThrownBy(() -> profileService.update(rename(username)))
                .isInstanceOf(UserValidationException.class).hasMessage(message);

        assertThat(user("me-me")).isEqualTo(before);
    }

    @Test
    @DisplayName("update(String, UserReq) - should change the user with that id")
    void updatesOtherUser() {
        assertThat(profileService.update("other", rename("renamed")).username()).isEqualTo("renamed");

        assertThat(user("other")).containsEntry("username", "renamed");
        assertThat(user("me-me")).containsEntry("username", "me-me");
    }

    @Test
    @DisplayName("update(String, UserReq) - should reject invalid values before an unknown user")
    void rejectsInvalidBeforeUnknown() {
        assertThatThrownBy(() -> profileService.update("unknown", rename("abc")))
                .isInstanceOf(UserValidationException.class);
        assertThatThrownBy(() -> profileService.update("unknown", rename("renamed")))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("updateAvatar(MultipartFile) - should store the file and its url")
    void storesAvatar() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});
        when(storageService.storeAvatar(file, "me-me")).thenReturn("/cdn/avatar.png");

        assertThat(profileService.updateAvatar(file).avatarUrl()).isEqualTo("/cdn/avatar.png");

        assertThat(user("me-me")).containsEntry("avatar_url", "/cdn/avatar.png");
    }

    @Test
    @DisplayName("updates - should need a logged-in user who exists")
    void needsLogin() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[]{1});
        SecurityHelper.mockNoLogin(authService);
        assertThatThrownBy(() -> profileService.update(rename("renamed"))).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> profileService.updateAvatar(file)).isInstanceOf(NotLoggedInException.class);

        SecurityHelper.mockUserLogin(authService, "unknown");
        assertThatThrownBy(() -> profileService.update(rename("renamed"))).isInstanceOf(NotLoggedInException.class);
        assertThatThrownBy(() -> profileService.updateAvatar(file)).isInstanceOf(NotLoggedInException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    @DisplayName("getCurrentUser() - should answer with empty fields for a user who does not exist")
    void showsNoUnknownUser() {
        SecurityHelper.mockUserLogin(authService, "unknown");

        assertThat(profileService.getCurrentUser())
                .isEqualTo(new UserRes(null, null, null, null, null, null, null, null, null, null, null, null));
    }

    @Test
    @DisplayName("delete(String) - should mark the user as deleted and free the username")
    void deletesUser() {
        profileService.delete("other");

        assertThat(user("other").get("deleted_at")).isNotNull();
        assertThat(profileService.list()).extracting(UserRes::id).containsExactly("me-me");
        assertThat(profileService.listAll()).extracting(UserRes::id).containsExactlyInAnyOrder("me-me", "other");
        assertThat(profileService.get("other").id()).isEqualTo("other");
    }

    @Test
    @DisplayName("responses - should show the points of each user")
    void showsPoints() {
        doReturn(Map.of("me-me", new UserPoints(12, 7), "other", new UserPoints(3, null)))
                .when(pointsLookup).getPointsByUserId(any());

        assertThat(profileService.listAll())
                .extracting(UserRes::id, UserRes::points, UserRes::lastReviewedPoints)
                .containsExactlyInAnyOrder(tuple("me-me", 12, 7), tuple("other", 3, null));
    }
}

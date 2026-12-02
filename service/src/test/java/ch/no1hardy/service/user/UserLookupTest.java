package ch.no1hardy.service.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class UserLookupTest extends UserModuleTestBase {
    @Autowired
    private UserLookup userLookup;

    private void confirm(String id) {
        set(id, "user_application_status = 1, application_reviewed_at = now(), email_verified_at = now()");
    }

    @Test
    @DisplayName("findUser() - should show the avatar and the state of the Application")
    void findsUser() {
        assertThat(userLookup.findUser("other"))
                .contains(new UserInfo("other", "other", Optional.empty(), false, false, false));

        set("other", "user_application_status = 2, application_reviewed_at = now(), avatar_url = '/a.png'");
        assertThat(userLookup.findUser("other"))
                .contains(new UserInfo("other", "other", Optional.of("/a.png"), false, false, true));

        confirm("other");
        assertThat(userLookup.findUser("other"))
                .contains(new UserInfo("other", "other", Optional.of("/a.png"), true, true, false));
        assertThat(userLookup.findUser("unknown")).isEmpty();
    }

    @Test
    @DisplayName("getConfirmedUsers() - should leave out users who are deleted, not approved or not verified")
    void listsConfirmedUsers() {
        confirm("me-me");
        confirm("other");
        assertThat(userLookup.getConfirmedUsers()).extracting(UserInfo::id)
                .containsExactlyInAnyOrder("me-me", "other");

        set("other", "email_verified_at = null");
        assertThat(userLookup.getConfirmedUsers()).extracting(UserInfo::id).containsExactly("me-me");

        set("me-me", "deleted_at = now()");
        assertThat(userLookup.getConfirmedUsers()).isEmpty();
    }

    @Test
    @DisplayName("countConfirmedUsers() - should count only the confirmed users")
    void countsConfirmedUsers() {
        assertThat(userLookup.countConfirmedUsers()).isZero();

        confirm("me-me");
        confirm("other");
        set("other", "deleted_at = now()");
        assertThat(userLookup.countConfirmedUsers()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllUsers(), getActiveUserIds() - should leave deleted users out of the active ones only")
    void listsUsers() {
        set("other", "deleted_at = now()");

        assertThat(userLookup.getAllUsers()).extracting(UserInfo::id).containsExactlyInAnyOrder("me-me", "other");
        assertThat(userLookup.getActiveUserIds()).containsExactly("me-me");
    }
}

package ch.no1hardy.service.user;

import ch.no1hardy.service.user.service.ApplicationService;
import ch.no1hardy.service.user.service.ProfileService;
import ch.no1hardy.service.user.service.SignupService;
import ch.no1hardy.service.user.web.UserReq;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserWritesTest extends UserModuleTestBase {
    private static final UserReq RENAME = new UserReq("renamed", null, null, null, null, null, null);

    private static final UserReq SIGNUP = new UserReq(
            "newcomer", "secret-password", "new@example.com", "New", "Comer", null, null
    );

    @Autowired
    private SignupService signupService;
    @Autowired
    private ProfileService profileService;
    @Autowired
    private ApplicationService applicationService;

    static Stream<Named<Consumer<UserWritesTest>>> writes() {
        return Stream.of(
                Named.of("update own profile", test -> test.profileService.update(RENAME)),
                Named.of("update profile", test -> test.profileService.update("me-me", RENAME)),
                Named.of(
                        "avatar", test -> test.profileService.updateAvatar(new MockMultipartFile("file", new byte[1]))
                ),
                Named.of("delete", test -> test.profileService.delete("me-me")),
                Named.of("approve", test -> test.applicationService.approveUser("me-me")),
                Named.of("deny", test -> test.applicationService.denyUser("me-me"))
        );
    }

    @ParameterizedTest
    @MethodSource("writes")
    @DisplayName("writes - should store nothing when they fail halfway")
    void storesNothingWhenFailing(Consumer<UserWritesTest> write) {
        when(storageService.storeAvatar(any(), anyString())).thenReturn("/cdn/avatar.png");
        doThrow(new IllegalStateException("no points")).when(pointsLookup).getPointsByUserId(any());
        Map<String, Object> before = user("me-me");

        assertThatThrownBy(() -> write.accept(this)).hasMessage("no points");

        assertThat(user("me-me")).isEqualTo(before);
    }

    @Test
    @DisplayName("create(UserReq) - should keep the user when no code can be issued")
    void keepsUserWithoutCode() {
        doThrow(new IllegalStateException("no code")).when(verificationService).issue(anyString(), any(), anyInt());

        assertThatThrownBy(() -> signupService.create(SIGNUP)).hasMessage("no code");

        assertThat(countUsers()).isEqualTo(3);
    }

    @Test
    @DisplayName("Application - should hand the notification over inside the review's transaction, which delivers it after the commit")
    void notifiesInTransaction() {
        List<Boolean> inTransaction = new ArrayList<>();
        doAnswer(call -> inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive()))
                .when(notificationService).send(any());

        applicationService.approveUser("me-me");
        applicationService.denyUser("me-me");

        assertThat(inTransaction).containsExactly(true, true);
    }

    @Test
    @DisplayName("create(UserReq) - should send no mail for a user who is not stored")
    void sendsNoMailWhenFailing() {
        doThrow(new IllegalStateException("no points")).when(pointsLookup).getPointsByUserId(any());

        assertThatThrownBy(() -> signupService.create(SIGNUP)).hasMessage("no points");

        verifyNoInteractions(verificationService, mailService);
    }
}

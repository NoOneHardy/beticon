package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.UserModuleTestBase;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationType;
import static org.mockito.ArgumentMatchers.anyList;
import java.sql.Timestamp;
import static org.mockito.Mockito.mockingDetails;

import ch.no1hardy.service.user.domain.UserNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.verify;

class ApplicationServiceTest extends UserModuleTestBase {
    @Autowired
    private ApplicationService applicationService;

    @Test
    @DisplayName("Application - should store the review and its time, and change both ways")
    void storesReview() {
        assertReview(() -> applicationService.approveUser("other"), 1);
        assertReview(() -> applicationService.denyUser("other"), 2);
        assertReview(() -> applicationService.approveUser("other"), 1);
    }

    private void assertReview(Runnable review, int status) {
        review.run();

        Map<String, Object> other = user("other");
        assertThat(((Number) other.get("user_application_status")).intValue()).isEqualTo(status);
        assertThat(((Timestamp) other.get("application_reviewed_at")).toLocalDateTime())
                .isCloseTo(LocalDateTime.now(), within(Duration.ofSeconds(30)));
    }

    @Test
    @DisplayName("Application - should keep the time of the first review when it is repeated")
    void keepsReviewTime() {
        set("other", "user_application_status = 2, application_reviewed_at = timestamp '2026-06-01 12:00:00'");
        Map<String, Object> before = user("other");
        applicationService.denyUser("other");
        assertThat(user("other")).isEqualTo(before);

        set("other", "user_application_status = 1");
        before = user("other");
        applicationService.approveUser("other");
        assertThat(user("other")).isEqualTo(before);
    }

    @Test
    @DisplayName("Application - should notify again, but store no review, when an approval has no time")
    void approvesWithoutReviewTime() {
        set("other", "user_application_status = 1");

        assertThat(applicationService.approveUser("other").applicationReviewedAt()).isNull();

        verify(notificationService).send(anyList());
    }

    @Test
    @DisplayName("Application - should reject an unknown user")
    void rejectsReviewOfUnknownUser() {
        assertThatThrownBy(() -> applicationService.approveUser("unknown")).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> applicationService.denyUser("unknown")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Application - should notify the user about a review, but not about a repeated one")
    void notifiesUser() {
        applicationService.approveUser("other");
        applicationService.approveUser("other");
        applicationService.denyUser("other");
        applicationService.denyUser("other");

        assertThat(mockingDetails(notificationService).getInvocations())
                .extracting(invocation -> invocation.getArgument(0)).containsExactly(
                        List.of(
                                new NotificationMessage(
                                        List.of("other"), NotificationType.APPROVAL, "Anfrage genehmigt",
                                        "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste.",
                                        "/leaderboard", Optional.empty()
                                )
                        ),
                        List.of(
                                new NotificationMessage(
                                        List.of("other"), NotificationType.REJECTION, "Anfrage abgelehnt",
                                        "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte" +
                                                " einen Admin oder lies dir die Teilnahmebedingungen erneut durch.",
                                        "/leaderboard", Optional.empty()
                                )
                        )
                );
    }
}

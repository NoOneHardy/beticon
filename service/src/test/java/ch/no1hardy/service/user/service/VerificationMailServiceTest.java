package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.notification.MailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class VerificationMailServiceTest {
    private final String code = "verify-code";
    private final MailService mailService = Mockito.mock();
    private final VerificationMailService service = new VerificationMailService(
            mailService, "https://beticon.test"
    );
    private final User user = new User();

    @BeforeEach
    void beforeEach() {
        user.setUsername("No1Hardy");
        user.setEmail("silas@test.ch");
    }

    @Test
    @DisplayName("sendEmailVerificationMail(User, code) - should link the page that confirms the code")
    void linksEmailConfirmation() {
        String link = "\"https://beticon.test/verify-email?code=" + code + "\"";
        when(mailService.sendMail(eq("silas@test.ch"), eq("Bestätige deine Emailadresse"), contains(link)))
                .thenReturn(true);

        assertThat(service.sendEmailVerificationMail(user, code)).isTrue();
    }

    @Test
    @DisplayName("sendPasswordResetMail(User, code) - should link the page that resets the password with the code")
    void linksPasswordReset() {
        String link = "\"https://beticon.test/password-reset?code=" + code + "\"";
        when(mailService.sendMail(eq("silas@test.ch"), eq("Password zurücksetzen"), contains(link))).thenReturn(true);

        assertThat(service.sendPasswordResetMail(user, code)).isTrue();
    }
}

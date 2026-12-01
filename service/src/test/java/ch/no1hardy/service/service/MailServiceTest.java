package ch.no1hardy.service.service;

import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.verification.VerificationCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;

class MailServiceTest {
    private final VerificationCode code = new VerificationCode();
    private final MailService service = Mockito.spy(new MailService());
    private final User user = new User();

    @BeforeEach
    void beforeEach() {
        ReflectionTestUtils.setField(service, "hostName", "https://beticon.test");
        user.setUsername("No1Hardy");
        user.setEmail("silas@test.ch");
    }

    @Test
    @DisplayName("sendEmailVerificationMail(User, code) - should link the page that confirms the code")
    void linksEmailConfirmation() {
        String link = "\"https://beticon.test/verify-email?code=" + code.getCode() + "\"";
        doReturn(true).when(service)
                .sendMail(eq("silas@test.ch"), eq("Bestätige deine Emailadresse"), contains(link));

        assertThat(service.sendEmailVerificationMail(user, code)).isTrue();
    }

    @Test
    @DisplayName("sendPasswordResetMail(User, code) - should link the page that resets the password with the code")
    void linksPasswordReset() {
        String link = "\"https://beticon.test/password-reset?code=" + code.getCode() + "\"";
        doReturn(true).when(service).sendMail(eq("silas@test.ch"), eq("Password zurücksetzen"), contains(link));

        assertThat(service.sendPasswordResetMail(user, code)).isTrue();
    }
}

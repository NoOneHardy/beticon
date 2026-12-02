package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.notification.MailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class VerificationMailService {
    private final MailService mailService;
    private final String hostName;

    public VerificationMailService(MailService mailService, @Value("${beticon.host.name}") String hostName) {
        this.mailService = mailService;
        this.hostName = hostName;
    }

    private String addSubHeading(String subHeading) {
        return "<h2>" + subHeading + "</h2>";
    }

    private String addParagraph(String paragraph) {
        return "<p>" + paragraph + "</p>";
    }

    private String addLink(String url, String text) {
        return "<a href=\"" + url + "\">" + text + "</a>";
    }

    public boolean sendEmailVerificationMail(User user, String code) {
        String subject = "Bestätige deine Emailadresse";
        String link = hostName + "/verify-email?code=" + code;

        String body = addParagraph("Hallo <b>" + user.getUsername() + "</b>,") +
                addParagraph(
                        "Klicke auf den folgenden Link, um deine Emailadresse zu bestätigen:&nbsp;" +
                                addLink(link, link)
                ) +
                addSubHeading("Wie geht es weiter?") +
                addParagraph(
                        "Nachdem du deine Emailadresse best&auml;tigt hast, wirst du für die manuelle Freischaltung durch einen Administrator vorgemerkt.<br>" +
                                "Du wirst per Email benachrichtigt, sobald dein Account freigeschaltet wurde.<br>" +
                                "In der Zwischenzeit kannst du aber bereits unlimitiert deine <b>Wetten platzieren.</b>"
                ) +
                addParagraph("Liebe Gr&uuml;sse,<br><b>Dein Beticon Team</b>");
        return mailService.sendMail(user.getEmail(), subject, body);
    }

    public boolean sendPasswordResetMail(User user, String code) {
        String subject = "Password zurücksetzen";
        String link = hostName + "/password-reset?code=" + code;

        String body = addParagraph("Hallo <b>" + user.getUsername() + "</b>,") +
                addParagraph(
                        "Für dein Konto wurde eine Zurücksetzung des Password beantragt.<br>Sollte dieser Antrag nicht von dir erstellt worden sein, empfehlen wir dir dein Password sicherheitshalber zu ändern und diese Mail zu ignorieren."
                ) +
                addParagraph("Um dein Password zu ändern, klicke auf den folgenden Link:&nbsp;" + addLink(link, link)) +
                addParagraph("Liebe Gr&uuml;sse,<br><b>Dein Beticon Team</b>");
        return mailService.sendMail(user.getEmail(), subject, body);
    }
}

package ch.no1hardy.service.user.service;

import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.web.UserRes;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.domain.UserApplicationStatus;
import ch.no1hardy.service.user.persistence.UserRepository;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class ApplicationService {
    private final NotificationService notificationService;
    private final UserResponseBuilder responses;
    private final UserRepository repository;

    @Transactional
    public UserRes approveUser(String id) throws UserNotFoundException {
        User user = getUser(id);
        if (user.isApproved()) return responses.toDto(user);

        user.approve();
        notifyUser(
                user, NotificationType.APPROVAL, "Anfrage genehmigt",
                "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste."
        );
        return responses.toDto(repository.save(user));
    }

    @Transactional
    public UserRes denyUser(String id) throws UserNotFoundException {
        User user = getUser(id);
        if (user.getUserApplicationStatus() == UserApplicationStatus.DENIED) return responses.toDto(user);

        user.deny();
        notifyUser(
                user, NotificationType.REJECTION, "Anfrage abgelehnt",
                "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte einen Admin oder lies dir die Teilnahmebedingungen erneut durch."
        );
        return responses.toDto(repository.save(user));
    }

    private User getUser(String id) {
        return repository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private void notifyUser(User user, NotificationType type, String title, String content) {
        notificationService.send(
                List.of(
                        new NotificationMessage(
                                List.of(user.getId()), type, title, content, "/leaderboard", Optional.empty()
                        )
                )
        );
    }
}

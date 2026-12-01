package ch.no1hardy.service.service;

import ch.no1hardy.service.exception.user.UserNotFoundException;
import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.model.user.UserApplicationStatus;
import ch.no1hardy.service.model.user.UserRepository;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class AdminService {
    private UserService userService;
    private NotificationService notificationService;
    private UserResponseBuilder responses;
    private UserRepository userRepository;

    public UserRes approveUser(@NotNull String id) throws UserNotFoundException {
        User user = userService.getRaw(id);
        if (user.isApproved()) return responses.toDto(user);

        user.approve();
        notifyUser(
                user, NotificationType.APPROVAL, "Anfrage genehmigt",
                "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste."
        );
        return responses.toDto(userRepository.save(user));
    }

    public UserRes denyUser(String id) throws UserNotFoundException {
        User user = userService.getRaw(id);
        if (user.getUserApplicationStatus() == UserApplicationStatus.DENIED) return responses.toDto(user);

        user.deny();
        notifyUser(
                user, NotificationType.REJECTION, "Anfrage abgelehnt",
                "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte einen Admin oder lies dir die Teilnahmebedingungen erneut durch."
        );
        return responses.toDto(userRepository.save(user));
    }

    private void notifyUser(User user, NotificationType type, String title, String content) {
        notificationService.send(
                List.of(new NotificationMessage(List.of(user.getId()), type, title, content, "/leaderboard"))
        );
    }
}

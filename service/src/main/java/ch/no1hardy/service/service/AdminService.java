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

    /**
     * Confirms a user by their ID.
     * @param id the ID of the user to confirm
     * @return the confirmed user as a UserRes object
     * @throws UserNotFoundException if the user with the given ID does not exist
     */
    public UserRes approveUser(@NotNull String id) throws UserNotFoundException {
        User user = userService.getRaw(id);
        if (user.isApproved()) return responses.toDto(user);

        user.approve();
        notificationService.send(
                List.of(
                        new NotificationMessage(
                                List.of(user.getId()), NotificationType.APPROVAL, "Anfrage genehmigt",
                                "Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste.", "/leaderboard"
                        )
                )
        );
        return responses.toDto(userRepository.save(user));
    }

    /**
     * Denies a user by their ID.
     * @param id the ID of the user to deny
     * @return the denied user as a UserRes object
     * @throws UserNotFoundException if the user with the given ID does not exist
     */
    public UserRes denyUser(String id) throws UserNotFoundException {
        User user = userService.getRaw(id);
        if (user.getUserApplicationStatus() == UserApplicationStatus.DENIED) return responses.toDto(user);

        user.deny();
        notificationService.send(
                List.of(
                        new NotificationMessage(
                                List.of(user.getId()), NotificationType.REJECTION, "Anfrage abgelehnt",
                                "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte einen Admin oder lies dir die Teilnahmebedingungen erneut durch.",
                                "/leaderboard"
                        )
                )
        );
        return responses.toDto(userRepository.save(user));
    }
}

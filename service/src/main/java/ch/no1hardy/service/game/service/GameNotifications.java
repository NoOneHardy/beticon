package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.user.UserLookup;
import ch.no1hardy.service.team.TeamRes;
import ch.no1hardy.service.team.TeamService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@AllArgsConstructor
public class GameNotifications {
    private final NotificationService notificationService;
    private final TeamService teamService;
    private final UserLookup userLookup;

    public void notifyUsersNewGame(Game game) {
        try {
            notificationService.sendOrLogFailure(List.of(newGameMessage(game)));
        } catch (RuntimeException e) {
            log.error("Notifying the users about the new Game {} failed", game.getId(), e);
        }
    }

    private NotificationMessage newGameMessage(Game game) {
        Map<String, TeamRes> teamsById = teamsOf(game);
        String content = String.format(
                "Am %s spielt %s gegen %s. Gib jetzt deinen Tipp ab.",
                dateOf(game),
                teamsById.get(game.getTeamGuestId()).name(),
                teamsById.get(game.getTeamHomeId()).name()
        );
        return message(game, NotificationType.NEW_GAME, "Neues Spiel!", content);
    }

    public void notifyUsersNewResult(Game game) {
        try {
            notificationService.sendOrLogFailure(List.of(newResultMessage(game)));
        } catch (RuntimeException e) {
            log.error("Notifying the users about the new Result of Game {} failed", game.getId(), e);
        }
    }

    private NotificationMessage newResultMessage(Game game) {
        Map<String, TeamRes> teamsById = teamsOf(game);
        String content = String.format(
                "Das Resultat vom %s - %s gegen %s - ist nun verfügbar.",
                dateOf(game),
                teamsById.get(game.getTeamHomeId()).name(),
                teamsById.get(game.getTeamGuestId()).name()
        );
        return message(game, NotificationType.NEW_RESULT, "Resultat verfügbar", content);
    }

    private Map<String, TeamRes> teamsOf(Game game) {
        return teamService.getTeamsById(List.of(game.getTeamHomeId(), game.getTeamGuestId()));
    }

    private String dateOf(Game game) {
        return game.getTimestamp().format(DateTimeFormatter.ofPattern("d.M.yy"));
    }

    private NotificationMessage message(Game game, NotificationType type, String title, String content) {
        return new NotificationMessage(
                userLookup.getActiveUserIds(), type, title, content,
                "/bets/" + game.getGroup().getId() + "/" + game.getId(), Optional.empty()
        );
    }
}

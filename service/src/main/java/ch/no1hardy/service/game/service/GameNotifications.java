package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.ResultChange;
import ch.no1hardy.service.game.ResultChanged;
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
        return message(game, NotificationType.NEW_GAME, "Neues Spiel!", content, Optional.empty());
    }

    public void notifyUsersOfResult(Game game, ResultChanged changed) {
        if (changed.change() == ResultChange.CORRECTION) notificationService.withdrawOrLogFailure(changed.resultId());
        try {
            notificationService.sendOrLogFailure(List.of(resultMessage(game, changed)));
        } catch (RuntimeException e) {
            log.error(
                    "Notifying the users about the {} of the Result of Game {} failed", changed.change(), game.getId(),
                    e
            );
        }
    }

    private NotificationMessage resultMessage(Game game, ResultChanged changed) {
        Map<String, TeamRes> teamsById = teamsOf(game);
        String content = String.format(
                "Das Resultat vom %s - %s gegen %s - %s.",
                dateOf(game),
                teamsById.get(game.getTeamHomeId()).name(),
                teamsById.get(game.getTeamGuestId()).name(),
                switch (changed.change()) {
                    case FIRST_ENTRY, CORRECTION -> "ist nun verfügbar";
                    case MODIFICATION -> "wurde aktualisiert";
                    case REMOVAL -> "wurde entfernt";
                }
        );
        String title = switch (changed.change()) {
            case FIRST_ENTRY, CORRECTION -> "Resultat verfügbar";
            case MODIFICATION -> "Resultat aktualisiert";
            case REMOVAL -> "Resultat entfernt";
        };
        return message(game, NotificationType.NEW_RESULT, title, content, Optional.of(changed.resultId()));
    }

    private Map<String, TeamRes> teamsOf(Game game) {
        return teamService.getTeamsById(List.of(game.getTeamHomeId(), game.getTeamGuestId()));
    }

    private String dateOf(Game game) {
        return game.getTimestamp().format(DateTimeFormatter.ofPattern("d.M.yy"));
    }

    private NotificationMessage message(
            Game game, NotificationType type, String title, String content, Optional<String> reference
    ) {
        return new NotificationMessage(
                userLookup.getActiveUserIds(), type, title, content,
                "/bets/" + game.getGroup().getId() + "/" + game.getId(), reference
        );
    }
}

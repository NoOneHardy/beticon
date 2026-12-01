package ch.no1hardy.service.service;

import ch.no1hardy.service.team.TeamService;
import ch.no1hardy.service.exception.notification.NotificationNotFoundException;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.game.GameInfo;
import ch.no1hardy.service.model.notification.Channel;
import ch.no1hardy.service.model.notification.Notification;
import ch.no1hardy.service.model.notification.NotificationRepository;
import ch.no1hardy.service.model.notification.NotificationType;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.team.TeamRes;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@AllArgsConstructor
public class NotificationService {
    private static final String RANKING_CHANGE = "their ranking change";

    private final UserService userService;
    private final GlobalDataService globalDataService;
    private final NotificationRepository repository;
    private final LeaderboardService leaderboardService;
    private final PreferencesService preferencesService;
    private final TeamService teamService;
    private final AfterCommit afterCommit;

    /**
     * Fetches a notification by its ID.
     *
     * @param id the ID of the notification to fetch
     * @return the Notification object if found
     * @throws NotificationNotFoundException if no notification with the given ID exists
     */
    public Notification getRaw(@NotNull String id) {
        return repository.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
    }

    /**
     * Marks a notification as read by setting its 'isRead' property to true.
     *
     * @param id the ID of the notification to mark as read
     * @throws NotificationNotFoundException if no notification with the given ID exists
     */
    public void markNotificationAsRead(@NotNull String id) throws NotificationNotFoundException {
        Notification notification = getRaw(id);
        notification.setIsRead(true);
        repository.save(notification);
        globalDataService.updateGlobalData();
    }

    public void notifyUsersNewGame(GameInfo game) {
        afterCommit.run(() -> {
            Map<String, TeamRes> teamsById = teamsOf(game);
            for (User user : userService.listRaw()) {
                createNewGameNotification(user, game, teamsById);
            }

            globalDataService.updateGlobalData();
        });
    }

    public void notifyUsersNewResult(GameInfo game) {
        afterCommit.run(() -> logFailure("the new Result of Game " + game.id(), () -> {
            Map<String, TeamRes> teamsById = teamsOf(game);
            for (User user : userService.listRaw()) {
                createNewResultNotification(user, game, teamsById);
            }

            globalDataService.updateGlobalData();
        }));
    }

    public void notifyUsersRankingChange() {
        logFailure(RANKING_CHANGE, () -> {
            // read before the commit: of several Results entered in one transaction, each has its own ranking
            List<RankingRes> leaderboard = leaderboardService.getLeaderboard();
            afterCommit.run(() -> logFailure(RANKING_CHANGE, () -> {
                for (RankingRes res : leaderboard) {
                    User user = userService.getRawByUsername(res.username());
                    int movement = res.prevRanking() - res.ranking();
                    createRankingNotification(user, movement);
                }

                globalDataService.updateGlobalData();
            }));
        });
    }

    private void logFailure(String subject, Runnable notify) {
        try {
            notify.run();
        } catch (RuntimeException e) {
            log.error("Notifying the users about {} failed", subject, e);
        }
    }

    /**
     * Notifies a user that their account has been approved.
     * This method creates a notification for the user indicating that their account has been approved
     * and updates the global data.
     *
     * @param user the user to notify
     */
    public void notifyUserApproval(@NotNull User user) {
        createApprovalNotification(user);
        globalDataService.updateGlobalData();
    }

    /**
     * Notifies a user that their account has been rejected.
     * This method creates a notification for the user indicating that their account has been rejected
     * and updates the global data.
     *
     * @param user the user to notify
     */
    public void notifyUserRejection(@NotNull User user) {
        createRejectionNotification(user);
        globalDataService.updateGlobalData();
    }

    private Map<String, TeamRes> teamsOf(GameInfo game) {
        return teamService.getTeamsById(List.of(game.teamHomeId(), game.teamGuestId()));
    }

    private void createNewGameNotification(User user, GameInfo game, Map<String, TeamRes> teamsById) {
        if (preferencesService.hasDisabledNotification(user, Channel.IN_APP, NotificationType.NEW_GAME)) return;

        String content = String.format(
                "Am %s spielt %s gegen %s. Gib jetzt deinen Tipp ab.",
                game.timestamp().format(DateTimeFormatter.ofPattern("d.M.yy")),
                teamsById.get(game.teamGuestId()).name(),
                teamsById.get(game.teamHomeId()).name()
        );

        repository.save(
                Notification.builder()
                        .type(NotificationType.NEW_GAME)
                        .title("Neues Spiel!")
                        .content(content)
                        .route("/bets/" + game.groupId() + "/" + game.id())
                        .userId(user.getId())
                        .build()
        );
    }

    private void createNewResultNotification(User user, GameInfo game, Map<String, TeamRes> teamsById) {
        if (preferencesService.hasDisabledNotification(user, Channel.IN_APP, NotificationType.NEW_RESULT)) return;

        String content = String.format(
                "Das Resultat vom %s - %s gegen %s - ist nun verfügbar.",
                game.timestamp().format(DateTimeFormatter.ofPattern("d.M.yy")),
                teamsById.get(game.teamHomeId()).name(),
                teamsById.get(game.teamGuestId()).name()
        );

        repository.save(
                Notification.builder()
                        .type(NotificationType.NEW_RESULT)
                        .title("Resultat verfügbar")
                        .content(content)
                        .route("/bets/" + game.groupId() + "/" + game.id())
                        .userId(user.getId())
                        .build()
        );
    }

    /**
     * Creates a ranking notification for a user based on their movement in the leaderboard.
     * This method constructs a notification indicating whether the user has moved up or down in the rankings
     * and saves it to the repository.
     *
     * @param user     the user to notify
     * @param movement the change in ranking position (positive for upward movement, negative for downward)
     */
    public void createRankingNotification(@NotNull User user, int movement) {
        if (preferencesService.hasDisabledNotification(user, Channel.IN_APP, NotificationType.RANKING_UPDATE)) return;

        if (movement == 0) return;

        StringBuilder content = new StringBuilder();
        if (movement > 0) content.append("Gratuliere");
        else content.append("Schade");

        content.append(", du bist in der Rangliste um ").append(Math.abs(movement));
        if (Math.abs(movement) == 1) content.append(" Platz ");
        else content.append(" Plätze ");

        if (movement > 0) content.append("aufgestiegen");
        else content.append("abgestiegen");
        content.append(".");

        repository.save(
                Notification.builder()
                        .type(NotificationType.RANKING_UPDATE)
                        .title(movement > 0 ? "Aufstieg!" : "Abstieg!")
                        .content(content.toString())
                        .route("/leaderboard")
                        .userId(user.getId())
                        .build()
        );
    }

    /**
     * Creates an approval notification for a user.
     * This method constructs a notification indicating that the user's account has been approved
     * and saves it to the repository.
     *
     * @param user the user to notify
     */
    public void createApprovalNotification(@NotNull User user) {
        repository.save(
                Notification.builder()
                        .type(NotificationType.APPROVAL)
                        .title("Anfrage genehmigt")
                        .content("Dein Account wurde freigeschaltet. Du bist nun auch in der Rangliste.")
                        .route("/leaderboard")
                        .userId(user.getId())
                        .build()
        );
    }

    /**
     * Creates a rejection notification for a user.
     * This method constructs a notification indicating that the user's account has been rejected
     * and saves it to the repository.
     *
     * @param user the user to notify
     */
    public void createRejectionNotification(@NotNull User user) {
        repository.save(
                Notification.builder()
                        .type(NotificationType.REJECTION)
                        .title("Anfrage abgelehnt")
                        .content(
                                "Dein Account wurde abgelehnt. Sollte dies ein Fehler sein, kontaktiere bitte einen Admin oder lies dir die Teilnahmebedingungen erneut durch."
                        )
                        .route("/leaderboard")
                        .userId(user.getId())
                        .build()
        );
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.model.game.ResultChanged;
import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Rescores inside the transaction of the Result entry, so a failed rescore also undoes the Result.
 */
@Component
@AllArgsConstructor
class ResultChangedListener {
    private final PointsService pointsService;
    private final BetRepository betRepository;
    private final NotificationService notificationService;

    @EventListener
    void rescore(ResultChanged event) {
        pointsService.snapshotLastReviewedPoints();
        pointsService.rescoreBetsAndTotals(betRepository.findAllByGameId(event.gameId()));
        if (event.result().isPresent()) notificationService.notifyUsersRankingChange();
    }
}

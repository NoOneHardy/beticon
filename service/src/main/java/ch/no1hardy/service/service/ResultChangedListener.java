package ch.no1hardy.service.service;

import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.game.ResultChanged;
import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
class ResultChangedListener {
    private final PointsService pointsService;
    private final BetRepository betRepository;
    private final NotificationService notificationService;

    // inside the transaction of the Result entry, so a failed rescore also undoes the Result
    @EventListener
    void rescore(ResultChanged event) {
        pointsService.snapshotLastReviewedPoints();
        pointsService.rescoreBetsAndTotals(betRepository.findAllByGameId(event.gameId()));
        if (event.result().isPresent()) notificationService.notifyUsersRankingChange();
    }
}

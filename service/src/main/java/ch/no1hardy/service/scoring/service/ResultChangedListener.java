package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.game.ResultChanged;
import ch.no1hardy.service.service.RankingNotificationService;
import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
class ResultChangedListener {
    private final RescoringService rescoringService;
    private final RankingNotificationService rankingNotificationService;

    // inside the transaction of the Result entry, so a failed rescore also undoes the Result
    @EventListener
    void rescore(ResultChanged event) {
        rescoringService.rescoreGame(event.gameId());
        if (event.result().isPresent()) rankingNotificationService.notifyUsersRankingChange();
    }
}

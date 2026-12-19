package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.game.ResultChange;
import ch.no1hardy.service.game.ResultChanged;
import ch.no1hardy.service.scoring.PointsRescored;
import lombok.AllArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
class ResultChangedListener {
    private final RescoringService rescoringService;
    private final ApplicationEventPublisher eventPublisher;

    // inside the transaction of the Result entry, so a failed rescore also undoes the Result
    @EventListener
    void rescore(ResultChanged event) {
        if (event.change() == ResultChange.CORRECTION) rescoringService.rescoreCorrectedGame(event.gameId());
        else rescoringService.rescoreGame(event.gameId());
        eventPublisher.publishEvent(new PointsRescored(event.gameId(), event.resultId()));
    }
}

package ch.no1hardy.service.game.service;

import ch.no1hardy.service.service.NotificationService;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.ResultChanged;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.ScoreRepository;
import ch.no1hardy.service.game.Scoreline;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Enters, corrects or removes the Result of a Game as one transaction: the Result and what the listeners of
 * {@link ResultChanged} save are saved together or not at all (ADR 0001, ADR 0003).
 */
@Service
@RequiredArgsConstructor
public class ResultEntryService {
    private final GameRepository repository;
    private final ScoreRepository scoreRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;
    private final GameResponseBuilder responses;

    @Transactional
    public BetGameRes enter(String id, ResultReq dto) {
        Game game = repository.findById(id).orElse(null);
        if (game == null) throw new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden");

        boolean blank = dto.scoreTeamHome() == null && dto.scoreTeamGuest() == null;
        Optional<Scoreline> scoreline = Scoreline.of(dto.scoreTeamHome(), dto.scoreTeamGuest());
        if (!blank && scoreline.isEmpty()) return responses.toDto(game);

        if (game.isKnockout() && scoreline.map(Scoreline::isTie).orElse(false)) {
            throw new KnockoutTieException(
                    "Game " + id + " is in a knockout group and cannot end in a tie",
                    "Spiel '" + id + "' ist in einer K.O.-Gruppe und kann nicht unentschieden enden"
            );
        }

        removeExistingResult(game);
        if (blank) return responses.toDto(repository.save(game));

        Score result = new Score();
        result.setScoreline(scoreline.get());
        result.setGame(game);
        result = scoreRepository.save(result);
        game.setResult(result);
        Game saved = repository.save(game);
        // the Result's change date is set on flush
        entityManager.flush();

        // before the event, so the new Result is notified about before the ranking change it leads to
        notificationService.notifyUsersNewResult(saved.toInfo());
        eventPublisher.publishEvent(new ResultChanged(id, scoreline));
        return responses.toDto(saved);
    }

    private void removeExistingResult(Game game) {
        Score existingResult = game.getResult();
        if (existingResult == null) return;

        game.setResult(null);
        scoreRepository.delete(existingResult);
        // the old Result must be gone before the corrected one is inserted (one Result per Game)
        entityManager.flush();
        eventPublisher.publishEvent(new ResultChanged(game.getId(), Optional.empty()));
    }
}

package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.ResultChange;
import ch.no1hardy.service.game.ResultChanged;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.ScoreRepository;
import ch.no1hardy.service.game.Scoreline;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ResultEntryService {
    private static final Duration CORRECTION_WINDOW = Duration.ofMinutes(5);

    private final GameRepository repository;
    private final ScoreRepository scoreRepository;
    private final GameNotifications notifications;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;
    private final GameResponseBuilder responses;

    public BetGameRes enter(String id, ResultReq dto) {
        Game game = repository.findById(id).orElse(null);
        if (game == null) throw new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden");

        boolean blank = Scoreline.isBlank(dto.scoreTeamHome(), dto.scoreTeamGuest());
        Optional<Scoreline> scoreline = Scoreline.of(dto.scoreTeamHome(), dto.scoreTeamGuest());
        if (!blank && scoreline.isEmpty()) return responses.toDto(game);

        if (game.getResult() != null && !game.getResult().isActive()) discardDeletedResult(game);
        Optional<Scoreline> current = Optional.ofNullable(game.getResult()).map(Score::getScoreline);
        if (scoreline.equals(current)) return responses.toDto(game);

        if (game.isKnockout() && scoreline.map(Scoreline::isTie).orElse(false)) {
            throw new KnockoutTieException(
                    "Game " + id + " is in a knockout group and cannot end in a tie",
                    "Spiel '" + id + "' ist in einer K.O.-Gruppe und kann nicht unentschieden enden"
            );
        }

        ResultChanged changed = scoreline.map(entered -> store(game, entered)).orElseGet(() -> remove(game));
        // sets the change date that the response shows
        entityManager.flush();

        // before the event, so the Result is notified about before the ranking change it leads to
        notifications.notifyUsersOfResult(game, changed);
        eventPublisher.publishEvent(changed);
        return responses.toDto(game);
    }

    private void discardDeletedResult(Game game) {
        scoreRepository.delete(game.getResult());
        game.setResult(null);
        // it must be gone before the new one is inserted (one Result per Game)
        entityManager.flush();
    }

    private ResultChanged store(Game game, Scoreline scoreline) {
        Score existing = game.getResult();
        if (existing != null) {
            existing.setScoreline(scoreline);
            return new ResultChanged(game.getId(), existing.getId(), kindOfReplacement(existing));
        }

        Score result = new Score();
        result.setScoreline(scoreline);
        result.setGame(game);
        game.setResult(scoreRepository.save(result));
        return new ResultChanged(game.getId(), game.getResult().getId(), ResultChange.FIRST_ENTRY);
    }

    private ResultChange kindOfReplacement(Score existing) {
        LocalDateTime correctableUntil = existing.getCreatedAt().plus(CORRECTION_WINDOW);
        return LocalDateTime.now().isAfter(correctableUntil) ? ResultChange.MODIFICATION : ResultChange.CORRECTION;
    }

    private ResultChanged remove(Game game) {
        Score removed = game.getResult();
        game.setResult(null);
        scoreRepository.delete(removed);
        return new ResultChanged(game.getId(), removed.getId(), ResultChange.REMOVAL);
    }
}

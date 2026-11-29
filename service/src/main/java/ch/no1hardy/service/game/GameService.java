package ch.no1hardy.service.game;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.service.GameResponseBuilder;
import ch.no1hardy.service.game.service.ResultEntryService;
import ch.no1hardy.service.service.NotificationService;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.game.web.GameReq;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.mapping.GameMapper;
import ch.no1hardy.service.team.TeamService;
import jakarta.persistence.EntityManager;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@AllArgsConstructor
public class GameService {
    private final GameRepository repository;
    private final ResultEntryService resultEntryService;
    private final GameMapper mapper;
    private final GameResponseBuilder responses;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final EntityManager entityManager;

    public List<BetGameRes> list() {
        return responses.toDto(getAllActiveGames());
    }

    @Transactional
    public BetGameRes create(GameReq dto) {
        Game game = mapper.toEntity(dto);
        game.setTeamHomeId(knownTeamId(dto.teamHome()));
        game.setTeamGuestId(knownTeamId(dto.teamGuest()));
        game = repository.save(game);
        // an incomplete Game must fail before anyone is notified about it
        entityManager.flush();

        notificationService.notifyUsersNewGame(game.toInfo());
        return responses.toDto(game);
    }

    /**
     * An unknown id becomes null, so it fails like a missing one instead of on the foreign key.
     */
    private String knownTeamId(String id) {
        return id != null && teamService.getTeamsById(List.of(id)).containsKey(id) ? id : null;
    }

    /**
     * A blank Result removes the existing one.
     */
    @Transactional
    public BetGameRes uploadResult(String id, ResultReq dto) {
        return resultEntryService.enter(id, dto);
    }

    public BetGameRes getGame(String id) {
        return responses.toDto(
                repository.findById(id).orElseThrow(
                        () -> new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden")
                )
        );
    }

    public List<BetGameRes> getUpcomingGames() {
        List<Game> upcoming = getAllActiveGames().stream()
                .filter(g -> !g.hasResult())
                .filter(g -> g.getTimestamp().isAfter(LocalDateTime.now()))
                .filter(g -> g.getTimestamp().isBefore(LocalDateTime.now().plusDays(5)))
                .sorted(Comparator.comparing(Game::getTimestamp))
                .limit(5)
                .toList();
        return responses.toDto(upcoming);
    }

    public List<BetGameRes> getRecentResults() {
        List<Game> recent = getAllActiveGames().stream()
                .filter(Game::hasResult)
                .sorted((g1, g2) -> g2.getResult().getUpdatedAt().compareTo(g1.getResult().getUpdatedAt()))
                .limit(5)
                .toList();
        return responses.toDto(recent);
    }

    public int countActiveGames() {
        return getAllActiveGames().size();
    }

    private List<Game> getAllActiveGames() {
        return repository.findAll().stream()
                .filter(Game::isActive)
                .toList();
    }
}

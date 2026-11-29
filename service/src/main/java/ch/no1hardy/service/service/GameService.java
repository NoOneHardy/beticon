package ch.no1hardy.service.service;

import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.exception.user.UserNotFoundException;
import ch.no1hardy.service.front.game.BetGameRes;
import ch.no1hardy.service.front.game.GameReq;
import ch.no1hardy.service.front.game.ResultReq;
import ch.no1hardy.service.mapper.GameMapper;
import ch.no1hardy.service.team.TeamService;
import ch.no1hardy.service.model.game.*;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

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

    public List<BetGameRes> list() {
        return responses.toDto(getAllActiveGames());
    }

    public BetGameRes create(GameReq dto) {
        Game game = mapper.toEntity(dto);
        game.setTeamHomeId(knownTeamId(dto.teamHome()));
        game.setTeamGuestId(knownTeamId(dto.teamGuest()));
        game = repository.save(game);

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
     * Enters, corrects or removes the Result of a Game, then notifies the users about a new Result.
     * The notifications run after the Result entry has committed, so a failing notification never undoes it.
     *
     * @param id  the ID of the Game
     * @param dto the Result; a blank one removes the existing Result
     * @return the updated Game
     */
    public BetGameRes uploadResult(String id, ResultReq dto) {
        ResultEntryService.ResultEntry entry = resultEntryService.enter(id, dto);
        if (entry.resultEntered()) {
            notificationService.notifyUsersNewResult(entry.game().toInfo());
            notificationService.notifyUsersRankingChange();
        }
        return entry.response();
    }

    public BetGameRes getGame(String id) {
        return responses.toDto(
                repository.findById(id).orElseThrow(
                        () -> new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden")
                )
        );
    }

    public List<BetGameRes> getUpcomingGames() throws NotLoggedInException {
        List<Game> upcoming = getAllActiveGames().stream()
                .filter(g -> !g.hasResult())
                .filter(g -> g.getTimestamp().isAfter(LocalDateTime.now()))
                .filter(g -> g.getTimestamp().isBefore(LocalDateTime.now().plusDays(5)))
                .sorted(Comparator.comparing(Game::getTimestamp))
                .limit(5)
                .toList();
        return responses.toDto(upcoming);
    }

    public List<BetGameRes> getRecentResults() throws NotLoggedInException, UserNotFoundException {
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

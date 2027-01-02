package ch.no1hardy.service.game;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.service.GameNotifications;
import ch.no1hardy.service.game.service.GameResponseBuilder;
import ch.no1hardy.service.game.service.ResultEntryService;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.game.web.GameReq;
import ch.no1hardy.service.game.web.ResultReq;
import ch.no1hardy.service.game.mapping.GameMapper;
import ch.no1hardy.service.team.TeamService;
import jakarta.persistence.EntityManager;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@AllArgsConstructor
public class GameService {
    private static final int DASHBOARD_GAMES = 5;

    private final GameRepository repository;
    private final ResultEntryService resultEntryService;
    private final GameMapper mapper;
    private final GameResponseBuilder responses;
    private final TeamService teamService;
    private final GameNotifications notifications;
    private final EntityManager entityManager;
    private final Clock clock;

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

        notifications.notifyUsersNewGame(game);
        return responses.toDto(game);
    }

    private String knownTeamId(String id) {
        return id != null && teamService.getTeamsById(List.of(id)).containsKey(id) ? id : null;
    }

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

    public NextGamesRes getNextGames() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Game> openForBetting = getAllActiveGames().stream()
                .filter(game -> game.isOpenForBetting(now))
                .sorted(Comparator.comparing(Game::getTimestamp))
                .toList();

        return new NextGamesRes(
                responses.toDto(openForBetting.stream().limit(DASHBOARD_GAMES).toList()),
                responses.countWithoutBet(openForBetting.stream().skip(DASHBOARD_GAMES).toList())
        );
    }

    public List<BetGameRes> getGamesInPlay() {
        LocalDateTime now = LocalDateTime.now(clock);
        return responses.toDto(
                getAllActiveGames().stream()
                        .filter(game -> !game.hasResult() && game.hasKickedOff(now))
                        .sorted(Comparator.comparing(Game::getTimestamp))
                        .toList()
        );
    }

    public LatestResultsRes getLatestResults() {
        List<Game> latest = getAllActiveGames().stream()
                .filter(Game::hasResult)
                .sorted(Comparator.comparing((Game game) -> game.getResult().getUpdatedAt()).reversed())
                .limit(DASHBOARD_GAMES)
                .toList();
        List<BetGameRes> games = responses.toDto(latest);

        int points = games.stream()
                .map(BetGameRes::bet)
                .filter(bet -> bet != null && bet.points() != null)
                .mapToInt(bet -> bet.points().total())
                .sum();

        return new LatestResultsRes(
                points,
                IntStream.range(0, latest.size())
                        .mapToObj(i -> new LatestResultRes(games.get(i), latest.get(i).getResult().isModified()))
                        .toList()
        );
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

package ch.no1hardy.service.game;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.persistence.Group;
import ch.no1hardy.service.game.persistence.GroupRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class TournamentService {
    private final GameRepository gameRepository;
    private final GroupRepository groupRepository;
    private final Clock clock;

    public TournamentPhase getPhase() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Game> games = getActiveGames();

        if (games.stream().noneMatch(game -> game.hasKickedOff(now))) return TournamentPhase.BEFORE;
        if (games.stream().allMatch(Game::hasResult) && hasGamesInLastGroup(games)) return TournamentPhase.FINISHED;
        return TournamentPhase.RUNNING;
    }

    public Optional<LocalDateTime> findFirstKickoff() {
        return getActiveGames().stream().map(Game::getTimestamp).min(Comparator.naturalOrder());
    }

    private boolean hasGamesInLastGroup(List<Game> games) {
        List<Group> groups = groupRepository.findAll().stream().filter(Group::isActive).toList();
        Integer lastOrder = groups.stream().map(Group::getOrder).max(Comparator.naturalOrder()).orElse(null);
        Set<String> groupsWithGames = games.stream().map(game -> game.getGroup().getId()).collect(Collectors.toSet());

        return groups.stream()
                .filter(group -> Objects.equals(group.getOrder(), lastOrder))
                .allMatch(group -> groupsWithGames.contains(group.getId()));
    }

    private List<Game> getActiveGames() {
        return gameRepository.findAll().stream().filter(Game::isActive).toList();
    }
}

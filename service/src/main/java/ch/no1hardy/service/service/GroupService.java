package ch.no1hardy.service.service;

import ch.no1hardy.service.exception.KnockoutTieException;
import ch.no1hardy.service.shared.error.MissingRequestBodyException;
import ch.no1hardy.service.shared.error.MissingRequestPropertyException;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.game.ResultReq;
import ch.no1hardy.service.front.game.ScoreReq;
import ch.no1hardy.service.front.group.CardGroupRes;
import ch.no1hardy.service.front.group.GroupOptionRes;
import ch.no1hardy.service.front.group.GroupReq;
import ch.no1hardy.service.front.group.GroupRes;
import ch.no1hardy.service.front.group.OverviewRes;
import ch.no1hardy.service.mapper.GroupMapper;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.group.Group;
import ch.no1hardy.service.model.group.GroupRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class GroupService {
    private final GroupRepository repository;
    private final GroupMapper mapper;
    private final GameService gameService;
    private final GameResponseBuilder responses;
    private final AuthService authService;
    private final BetLookup betLookup;

    public GroupRes create(GroupReq dto) {
        if (dto == null) throw new MissingRequestBodyException();
        if (dto.name() == null) throw new MissingRequestPropertyException("name", "string");
        if (dto.isKnockout() == null) throw new MissingRequestPropertyException("isKnockout", "boolean");
        if (dto.order() == null) throw new MissingRequestPropertyException("order", "number");

        Group group = repository.save(mapper.toEntity(dto));
        return responses.toDto(group);
    }

    private List<Group> listRaw() {
        return repository.findAll().stream()
                .filter(Group::isActive)
                .toList();
    }

    public List<GroupOptionRes> listOptions() {
        return listRaw().stream()
                .sorted(Comparator.comparing(Group::getOrder).thenComparing(Group::getName))
                .map(
                        group -> new GroupOptionRes(
                                group.getId(),
                                group.getName(),
                                group.getIsKnockout(),
                                group.getOrder(),
                                group.getThumbnail()
                        )
                )
                .toList();
    }

    public GroupRes getGroup(String id) {
        Group group = repository.findById(id).orElse(null);
        if (group == null) throw new NotFoundException(
                "Group " + id + " not found", "Gruppe '" + id + "' nicht gefunden"
        );
        return responses.toDto(group);
    }

    public Set<String> getActiveGameIds(String id) {
        return repository.findById(id).orElseThrow(
                () -> new NotFoundException("Group " + id + " not found", "Gruppe '" + id + "' nicht gefunden")
        ).getGames().stream().filter(Game::isActive).map(Game::getId).collect(Collectors.toSet());
    }

    public GroupRes updateResults(String id, List<ResultReq> results) {
        Group group = repository.findById(id).orElseThrow(
                () -> new NotFoundException("Group " + id + " not found", "Gruppe '" + id + "' nicht gefunden")
        );

        for (ResultReq result : results.stream().filter(ScoreReq::isValid).toList()) {
            Optional<Game> gameOptional = group.getGames().stream()
                    .filter(g -> g.isActive() && g.getId().equals(result.game())).findFirst();
            if (gameOptional.isEmpty()) continue;

            Game game = gameOptional.get();
            if (game.getResult() != null && game.getResult().isActive()) {
                if (Objects.equals(game.getResult().getScoreTeamGuest(), result.scoreTeamGuest())
                        && Objects.equals(game.getResult().getScoreTeamHome(), result.scoreTeamHome())) continue;
            }

            try {
                gameService.uploadResult(result.game(), result);
            } catch (KnockoutTieException e) {
                throw new KnockoutTieException(
                        e.getMessage(), "Diese Gruppe ist eine K.O.-Phase. Spiele können nicht unentschieden enden."
                );
            }
        }
        return responses.toDto(group);
    }

    private Double getOverallPercentage() throws NotLoggedInException {
        return getOverallPercentage(authService.getLoggedInUserId().orElseThrow(NotLoggedInException::new));
    }

    public Double getOverallPercentage(String userId) {
        long games = countActiveGames();
        return games == 0 ? 0.0 : (double) (betLookup.countActiveBets(userId) * 100L) / games;
    }

    private long countActiveGames() {
        return listRaw().stream().flatMap(group -> group.getGames().stream()).filter(Game::isActive).count();
    }

    public Double getOverallResultPercentage() {
        long totalResults = listRaw().stream()
                .map(Group::getGames)
                .flatMap(List::stream)
                .filter(Game::isActive)
                .filter(Game::hasResult)
                .count();
        long games = countActiveGames();

        if (games == 0) return 0.0;
        return (double) (totalResults * 100) / games;
    }

    public List<CardGroupRes> getCardGroups() {
        return responses.toCards(listRaw().stream().filter(group -> !group.getGames().isEmpty()).toList());
    }

    public OverviewRes getOverview() {
        return new OverviewRes(
                this.getOverallPercentage(),
                this.getOverallResultPercentage(),
                this.getCardGroups()
        );
    }
}

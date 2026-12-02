package ch.no1hardy.service.service;

import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.exception.BetPlaceException;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.mapper.BetMapper;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.game.GameInfo;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.shared.helper.DateHelper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@AllArgsConstructor
public class BetService {
    private final GameLookup gameLookup;
    private final BetRepository betRepository;
    private final CurrentUserService currentUserService;
    private final GameService gameService;
    private final GroupService groupService;
    private final BetMapper mapper;

    public BetGameRes uploadBet(String id, BetReq dto)
            throws BetPlaceException, NotFoundException, NotLoggedInException {
        placeBet(id, dto);
        return gameService.getGame(id);
    }

    public GroupRes updateBets(String id, List<BetReq> bets) {
        Set<String> gameIds = groupService.getActiveGameIds(id);

        for (BetReq bet : bets.stream().filter(BetReq::isValid).toList()) {
            if (!gameIds.contains(bet.game())) continue;

            try {
                placeBet(bet.game(), bet);
            } catch (BetPlaceException e) {
                throw new BetPlaceException(e.getMessage(), "Eines der Spiele hat bereits begonnen.");
            } catch (KnockoutTieException e) {
                throw new KnockoutTieException(
                        e.getMessage(), "Diese Gruppe ist eine K.O.-Phase. Spiele können nicht unentschieden enden."
                );
            }
        }
        return groupService.getGroup(id);
    }

    private void placeBet(String id, BetReq dto) {
        Optional<GameInfo> found = gameLookup.findGame(id);
        User user = currentUserService.getLoggedInUser().orElseThrow(NotLoggedInException::new);
        GameInfo game = found.orElseThrow(
                () -> new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden")
        );

        if (DateHelper.isBeforeNow(game.timestamp())) {
            throw new BetPlaceException("Game " + id + " has already started", "Dieses Spiel hat bereits begonnen");
        }

        if (game.isKnockout() && dto.isTie()) {
            throw new KnockoutTieException(
                    "Game " + id + " is in a knockout group and cannot end in a tie",
                    "Spiel '" + id + "' ist in einer K.O.-Gruppe und kann nicht unentschieden enden"
            );
        }

        if (game.result().isPresent() || !dto.isValid()) return;

        betRepository.findAllByUser_IdAndGameIdIn(user.getId(), List.of(id)).stream()
                .findFirst()
                .ifPresent(betRepository::delete);
        if (dto.isNull()) return;

        Bet bet = mapper.toEntity(dto);
        bet.setGameId(id);
        bet.setUser(user);
        betRepository.save(bet);
    }
}

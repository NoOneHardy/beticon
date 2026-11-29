package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.exception.BetPlaceException;
import ch.no1hardy.service.exception.KnockoutTieException;
import ch.no1hardy.service.front.game.BetGameRes;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.front.group.GroupRes;
import ch.no1hardy.service.mapper.GameMapper;
import ch.no1hardy.service.mapper.UserHelper;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.GameRepository;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.shared.helper.DateHelper;
import ch.no1hardy.service.shared.helper.ListHelper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
public class BetService {
    private final GameRepository gameRepository;
    private final BetRepository betRepository;
    private final CurrentUserService currentUserService;
    private final GameService gameService;
    private final GroupService groupService;
    private final GameMapper mapper;
    private final UserHelper userHelper;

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
                uploadBet(bet.game(), bet);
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
        Game game = gameRepository.findById(id).orElse(null);
        User user = currentUserService.getLoggedInUser().orElseThrow(NotLoggedInException::new);
        if (game == null) throw new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden");

        if (DateHelper.isBeforeNow(game.getTimestamp())) {
            throw new BetPlaceException("Game " + id + " has already started", "Dieses Spiel hat bereits begonnen");
        }

        if (game.getGroup().getIsKnockout() && dto.isTie()) {
            throw new KnockoutTieException(
                    "Game " + id + " is in a knockout group and cannot end in a tie",
                    "Spiel '" + id + "' ist in einer K.O.-Gruppe und kann nicht unentschieden enden"
            );
        }

        if (game.getResult() != null || !dto.isValid()) return;

        removeExistingBet(game, user);
        if (dto.isNull()) return;

        Bet bet = mapper.toEntity(dto);
        bet.setGame(game);
        bet.setUser(user);
        bet = betRepository.save(bet);
        game.setBets(ListHelper.add(game.getBets(), bet));
        user.setBets(ListHelper.add(user.getBets(), bet));
        gameRepository.save(game);
    }

    private void removeExistingBet(Game game, User user) {
        Bet existingBet = userHelper.getUserBet(game.getBets());
        if (existingBet != null) {
            game.setBets(ListHelper.remove(game.getBets(), existingBet));
            user.setBets(ListHelper.remove(user.getBets(), existingBet));

            betRepository.delete(existingBet);
        }
    }
}

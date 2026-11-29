package ch.no1hardy.service.bet.service;

import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.GameService;
import ch.no1hardy.service.game.GroupService;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.bet.domain.BetPlaceException;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.bet.web.BetReq;
import ch.no1hardy.service.bet.domain.Joker;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.bet.persistence.BetRepository;
import ch.no1hardy.service.game.GameInfo;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.shared.error.NotFoundException;
import ch.no1hardy.service.shared.helper.DateHelper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@AllArgsConstructor
public class BetPlacementService {
    private final GameLookup gameLookup;
    private final BetRepository betRepository;
    private final AuthService authService;
    private final GameService gameService;
    private final GroupService groupService;

    @Transactional
    public BetGameRes uploadBet(String id, BetReq dto)
            throws BetPlaceException, NotFoundException, NotLoggedInException {
        placeBet(id, dto);
        return gameService.getGame(id);
    }

    @Transactional
    public GroupRes updateBets(String id, List<BetReq> bets) {
        Set<String> gameIds = groupService.getActiveGameIds(id);

        for (BetReq bet : bets.stream().filter(this::isValid).toList()) {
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
        String userId = authService.getLoggedInUserId().orElseThrow(NotLoggedInException::new);
        GameInfo game = found.orElseThrow(
                () -> new NotFoundException("Game " + id + " not found", "Spiel '" + id + "' nicht gefunden")
        );

        if (DateHelper.isBeforeNow(game.timestamp())) {
            throw new BetPlaceException("Game " + id + " has already started", "Dieses Spiel hat bereits begonnen");
        }

        Optional<Scoreline> scoreline = Scoreline.of(dto.scoreTeamHome(), dto.scoreTeamGuest());
        if (game.isKnockout() && scoreline.map(Scoreline::isTie).orElse(false)) {
            throw new KnockoutTieException(
                    "Game " + id + " is in a knockout group and cannot end in a tie",
                    "Spiel '" + id + "' ist in einer K.O.-Gruppe und kann nicht unentschieden enden"
            );
        }

        if (game.result().isPresent() || !isValid(dto)) return;

        betRepository.findAllByUserIdAndGameIdIn(userId, List.of(id)).stream()
                .findFirst()
                .ifPresent(betRepository::delete);
        if (scoreline.isEmpty()) return;

        Bet bet = new Bet();
        bet.setGameId(id);
        bet.setUserId(userId);
        bet.setScoreline(scoreline.get());
        bet.setJoker(Joker.of(dto.joker()).orElseThrow().multiplier());
        betRepository.save(bet);
    }

    private boolean isValid(BetReq dto) {
        boolean blank = Scoreline.isBlank(dto.scoreTeamHome(), dto.scoreTeamGuest());
        boolean hasScoreline = Scoreline.of(dto.scoreTeamHome(), dto.scoreTeamGuest()).isPresent();
        return Joker.of(dto.joker()).isPresent() && (blank || hasScoreline);
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.BetRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
@AllArgsConstructor
public class BetService {
    private final BetRepository repository;

    public List<BetInfo> getAllBets() {
        return toInfos(repository.findAll());
    }

    public List<BetInfo> getBetsById(Collection<String> ids) {
        return toInfos(repository.findAllById(ids));
    }

    public List<BetInfo> getBetsOfGame(String gameId) {
        return toInfos(repository.findAllByGameId(gameId));
    }

    public List<BetInfo> getActiveBetsOfUsers(Collection<String> userIds) {
        return toInfos(repository.findAllByUser_IdInAndDeletedAtIsNull(userIds));
    }

    private List<BetInfo> toInfos(List<Bet> bets) {
        return bets.stream().map(Bet::toInfo).toList();
    }
}

package ch.no1hardy.service.bet;

import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.bet.persistence.BetRepository;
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

    public List<BetInfo> getBetsOfUsers(Collection<String> userIds) {
        return toInfos(repository.findAllByUserIdIn(userIds));
    }

    public List<BetInfo> getActiveBetsOfUsers(Collection<String> userIds) {
        return toInfos(repository.findAllByUserIdInAndDeletedAtIsNull(userIds));
    }

    public int countGoalsOfActiveBets(Collection<String> userIds) {
        return getActiveBetsOfUsers(userIds).stream().mapToInt(bet -> bet.scoreline().total()).sum();
    }

    private List<BetInfo> toInfos(List<Bet> bets) {
        return bets.stream().map(Bet::toInfo).toList();
    }
}

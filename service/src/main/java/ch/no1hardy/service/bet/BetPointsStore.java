package ch.no1hardy.service.bet;

import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.bet.persistence.BetRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class BetPointsStore {
    private final BetRepository repository;

    @Transactional
    public void storePointsOrClear(Collection<String> betIds, Map<String, Integer> pointsByBetId) {
        List<Bet> bets = repository.findAllById(betIds);
        bets.forEach(bet -> bet.setPoints(pointsByBetId.get(bet.getId())));
        repository.saveAll(bets);
    }

    public Map<String, Integer> sumPointsByUserId(Collection<String> userIds) {
        Map<String, Integer> sums = userIds.stream().distinct().collect(Collectors.toMap(id -> id, id -> 0));
        repository.sumPointsByUser(userIds).forEach(sum -> sums.put(sum.getUserId(), sum.getPoints()));
        return sums;
    }
}

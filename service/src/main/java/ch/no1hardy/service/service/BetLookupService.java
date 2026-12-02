package ch.no1hardy.service.service;

import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.mapper.UserHelper;
import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.BetRepository;
import ch.no1hardy.service.game.PlacedBet;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
class BetLookupService implements BetLookup {
    private final BetRepository repository;
    private final UserHelper userHelper;

    @Override
    public Map<String, PlacedBet> getBetsByGameId(String userId, Collection<String> gameIds) {
        return repository.findAllByUser_IdAndGameIdIn(userId, gameIds).stream()
                .map(Bet::toPlacedBet)
                .collect(Collectors.toMap(PlacedBet::gameId, Function.identity(), (first, second) -> first));
    }

    @Override
    public int countActiveBets(String userId) {
        return (int) repository.findAllByUser_Id(userId).stream().filter(Bet::isActive).count();
    }

    @Override
    public JokerQuota getJokerQuota(Optional<String> userId) {
        List<Bet> bets = userId.map(repository::findAllByUser_Id).orElse(List.of());
        return new JokerQuota(
                userHelper.getRemainingDoubleJokers(bets),
                userHelper.getRemainingTripleJokers(bets),
                userHelper.getDoubleJokerLimit(),
                userHelper.getTripleJokerLimit()
        );
    }
}

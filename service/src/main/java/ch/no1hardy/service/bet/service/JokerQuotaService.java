package ch.no1hardy.service.bet.service;

import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.game.JokerQuota;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class JokerQuotaService {
    private final int doubleJokerLimit;
    private final int tripleJokerLimit;

    public JokerQuotaService(
            @Value("${beticon.joker.double}") int doubleJokerLimit,
            @Value("${beticon.joker.triple}") int tripleJokerLimit
    ) {
        this.doubleJokerLimit = doubleJokerLimit;
        this.tripleJokerLimit = tripleJokerLimit;
    }

    public JokerQuota getQuota(List<Bet> bets) {
        return new JokerQuota(
                doubleJokerLimit - countJokers(bets, 2),
                tripleJokerLimit - countJokers(bets, 3),
                doubleJokerLimit,
                tripleJokerLimit
        );
    }

    private int countJokers(List<Bet> bets, int multiplier) {
        return (int) bets.stream().filter(bet -> bet.getJoker() == multiplier).count();
    }
}

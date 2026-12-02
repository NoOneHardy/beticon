package ch.no1hardy.service.mapper;

import ch.no1hardy.service.model.game.Bet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserHelper {
    @Value("${beticon.joker.double}")
    private Integer doubleJokerLimit;
    @Value("${beticon.joker.triple}")
    private Integer tripleJokerLimit;

    public Integer getDoubleJokerLimit() {
        return doubleJokerLimit;
    }

    public Integer getTripleJokerLimit() {
        return tripleJokerLimit;
    }

    public int getRemainingDoubleJokers(List<Bet> bets) {
        return doubleJokerLimit - (int) bets.stream().filter(bet -> bet.getJoker() == 2).count();
    }

    public int getRemainingTripleJokers(List<Bet> bets) {
        return tripleJokerLimit - (int) bets.stream().filter(bet -> bet.getJoker() == 3).count();
    }
}

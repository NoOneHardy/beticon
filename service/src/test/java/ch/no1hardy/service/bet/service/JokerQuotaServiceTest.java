package ch.no1hardy.service.bet.service;

import ch.no1hardy.service.bet.persistence.Bet;
import ch.no1hardy.service.game.JokerQuota;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class JokerQuotaServiceTest {
    private final JokerQuotaService service = new JokerQuotaService(10, 6);

    private static List<Bet> betsWithJokers(int... jokers) {
        return IntStream.of(jokers).mapToObj(joker -> {
            Bet bet = new Bet();
            bet.setJoker(joker);
            return bet;
        }).toList();
    }

    @Test
    @DisplayName("getQuota() - should leave the whole limit without bets")
    void leavesWholeLimitWithoutBets() {
        assertThat(service.getQuota(List.of())).isEqualTo(new JokerQuota(10, 6, 10, 6));
    }

    @Test
    @DisplayName("getQuota() - should take each joker off its own limit and ignore bets without one")
    void takesEachJokerOffItsOwnLimit() {
        assertThat(service.getQuota(betsWithJokers(1, 2, 2, 3, 1, 3, 3))).isEqualTo(new JokerQuota(8, 3, 10, 6));
    }
}

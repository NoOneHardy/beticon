package ch.no1hardy.service.mapper;

import ch.no1hardy.service.model.game.Bet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@SpringBootTest
public class UserHelperTest {
    @Autowired
    private UserHelper userHelper;

    @Test
    @DisplayName("getDoubleJokerLimit() - should return the ×2 Joker limit from application properties")
    void shouldReturnDoubleJokerLimit() {
        assertThat(userHelper.getDoubleJokerLimit()).isEqualTo(10);
    }

    @Test
    @DisplayName("getTripleJokerLimit() - should return the ×3 Joker limit from application properties")
    void shouldReturnTripleJokerLimit() {
        assertThat(userHelper.getTripleJokerLimit()).isEqualTo(6);
    }

    @Test
    void shouldCalculateRemainingDoubleJokers() {
        Bet bet = new Bet();
        bet.setJoker(2);
        Bet bet2 = new Bet();
        bet2.setJoker(2);

        assertThat(userHelper.getRemainingDoubleJokers(List.of(bet, bet2))).isEqualTo(8);
    }

    @Test
    void shouldReturnDoubleJokerLimitIfNoBetsWereFound() {
        assertThat(userHelper.getRemainingDoubleJokers(List.of())).isEqualTo(10);
    }

    @Test
    void shouldIgnore1And3Jokers() {
        Bet joker2 = new Bet();
        joker2.setJoker(2);

        Bet joker1 = new Bet();
        joker1.setJoker(1);

        Bet joker3 = new Bet();
        joker3.setJoker(3);

        assertThat(userHelper.getRemainingDoubleJokers(List.of(joker1, joker2, joker3))).isEqualTo(9);
    }

    @Test
    void shouldCalculateRemainingTripleJokers() {
        Bet bet = new Bet();
        bet.setJoker(3);
        Bet bet2 = new Bet();
        bet2.setJoker(3);

        assertThat(userHelper.getRemainingTripleJokers(List.of(bet, bet2))).isEqualTo(4);
    }

    @Test
    void shouldReturnTripleJokerLimitIfNoBetsWereFound() {
        assertThat(userHelper.getRemainingTripleJokers(List.of())).isEqualTo(6);
    }

    @Test
    void shouldIgnore1And2Jokers() {
        Bet joker2 = new Bet();
        joker2.setJoker(2);

        Bet joker1 = new Bet();
        joker1.setJoker(1);

        Bet joker3 = new Bet();
        joker3.setJoker(3);

        assertThat(userHelper.getRemainingTripleJokers(List.of(joker1, joker2, joker3))).isEqualTo(5);
    }
}

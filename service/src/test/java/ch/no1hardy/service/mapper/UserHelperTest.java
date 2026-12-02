package ch.no1hardy.service.mapper;

import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.service.CurrentUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
public class UserHelperTest {
    @MockitoBean
    private CurrentUserService service;

    @Autowired
    private UserHelper userHelper;

    private final User user = new User();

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

        user.setBets(List.of(bet, bet2));

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingDoubleJokers()).isEqualTo(8);
    }

    @Test
    void shouldReturnDoubleJokerLimitIfNoBetsWereFound() {
        user.setBets(List.of());

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingDoubleJokers()).isEqualTo(10);
    }

    @Test
    void shouldReturnDoubleJokerLimitIfNoUserIsFound() {
        when(service.getLoggedInUser()).thenReturn(Optional.empty());
        assertThat(userHelper.getRemainingDoubleJokers()).isEqualTo(10);
    }

    @Test
    void shouldIgnore1And3Jokers() {
        Bet joker2 = new Bet();
        joker2.setJoker(2);

        Bet joker1 = new Bet();
        joker1.setJoker(1);

        Bet joker3 = new Bet();
        joker3.setJoker(3);

        user.setBets(List.of(joker1, joker2, joker3));

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingDoubleJokers()).isEqualTo(9);
    }

    @Test
    void shouldCalculateRemainingTripleJokers() {
        Bet bet = new Bet();
        bet.setJoker(3);
        Bet bet2 = new Bet();
        bet2.setJoker(3);

        user.setBets(List.of(bet, bet2));

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingTripleJokers()).isEqualTo(4);
    }

    @Test
    void shouldReturnTripleJokerLimitIfNoBetsWereFound() {
        user.setBets(List.of());

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingTripleJokers()).isEqualTo(6);
    }

    @Test
    void shouldReturnTripleJokerLimitIfNoUserIsFound() {
        when(service.getLoggedInUser()).thenReturn(Optional.empty());
        assertThat(userHelper.getRemainingTripleJokers()).isEqualTo(6);
    }

    @Test
    void shouldIgnore1And2Jokers() {
        Bet joker2 = new Bet();
        joker2.setJoker(2);

        Bet joker1 = new Bet();
        joker1.setJoker(1);

        Bet joker3 = new Bet();
        joker3.setJoker(3);

        user.setBets(List.of(joker1, joker2, joker3));

        when(service.getLoggedInUser()).thenReturn(Optional.of(user));

        assertThat(userHelper.getRemainingTripleJokers()).isEqualTo(5);
    }
}

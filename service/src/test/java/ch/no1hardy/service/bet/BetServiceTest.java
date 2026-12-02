package ch.no1hardy.service.bet;

import ch.no1hardy.service.game.Scoreline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BetServiceTest extends BetModuleTestBase {
    private static final BetInfo MY_BET = new BetInfo("me-g1", "me", "g1", new Scoreline(2, 1), 3);

    @Autowired
    private BetService service;

    @BeforeEach
    void beforeEach() {
        insertBet("me", "g1", 2, 1, 3);
        insertBet("me", "g2", 0, 0, 1);
        insertBet("other", "g1", 1, 1, 1);
        delete("me-g2");
    }

    @Test
    @DisplayName("getAllBets() - should hand out every bet, deleted ones included")
    void handsOutAllBets() {
        assertThat(service.getAllBets()).contains(MY_BET)
                .extracting(BetInfo::id).containsExactlyInAnyOrder("me-g1", "me-g2", "other-g1");
    }

    @Test
    @DisplayName("getBetsById() - should leave out unknown ids")
    void findsBetsById() {
        assertThat(service.getBetsById(List.of("me-g1", "x"))).containsExactly(MY_BET);
        assertThat(service.getBetsById(List.of())).isEmpty();
    }

    @Test
    @DisplayName("getBetsOfGame() - should hand out the game's bets of every user, deleted ones included")
    void findsBetsOfGame() {
        assertThat(service.getBetsOfGame("g1")).extracting(BetInfo::id)
                .containsExactlyInAnyOrder("me-g1", "other-g1");
        assertThat(service.getBetsOfGame("g2")).extracting(BetInfo::id).containsExactly("me-g2");
    }

    @Test
    @DisplayName("getBetsOfUsers() - should hand out the users' bets, deleted ones included")
    void findsBetsOfUsers() {
        assertThat(service.getBetsOfUsers(List.of("me"))).contains(MY_BET)
                .extracting(BetInfo::id).containsExactlyInAnyOrder("me-g1", "me-g2");
        assertThat(service.getBetsOfUsers(List.of("me", "other"))).extracting(BetInfo::id)
                .containsExactlyInAnyOrder("me-g1", "me-g2", "other-g1");
        assertThat(service.getBetsOfUsers(List.of())).isEmpty();
    }

    @Test
    @DisplayName("getActiveBetsOfUsers() - should leave out deleted bets and bets of other users")
    void findsActiveBetsOfUsers() {
        assertThat(service.getActiveBetsOfUsers(List.of("me"))).containsExactly(MY_BET);
        assertThat(service.getActiveBetsOfUsers(List.of("me", "other"))).extracting(BetInfo::id)
                .containsExactlyInAnyOrder("me-g1", "other-g1");
        assertThat(service.getActiveBetsOfUsers(List.of())).isEmpty();
    }

    @Test
    @DisplayName("countGoalsOfActiveBets() - should add up the goals of the users' bets, without deleted ones")
    void countsGoalsOfActiveBets() {
        insertBet("me", "g3", 3, 3, 1);
        delete("me-g3");

        assertThat(service.countGoalsOfActiveBets(List.of("me"))).isEqualTo(3);
        assertThat(service.countGoalsOfActiveBets(List.of("me", "other"))).isEqualTo(5);
        assertThat(service.countGoalsOfActiveBets(List.of())).isZero();
    }
}

package ch.no1hardy.service.bet.service;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.bet.BetModuleTestBase;
import ch.no1hardy.service.bet.domain.BetPlaceException;
import ch.no1hardy.service.bet.web.BetReq;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.GameInfo;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.KnockoutTieException;
import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.shared.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class BetPlacementServiceTest extends BetModuleTestBase {
    private final LocalDateTime tomorrow = LocalDateTime.now().plusDays(1);
    private final LocalDateTime yesterday = LocalDateTime.now().minusDays(1);

    @Autowired
    private BetPlacementService service;
    @Autowired
    private BetLookup betLookup;

    private final List<PlacedBet> betsSeenByTheResponse = new ArrayList<>();

    @BeforeEach
    void beforeEach() {
        betsSeenByTheResponse.clear();
        SecurityHelper.mockUserLogin(authService, "me");
        when(groupService.getActiveGameIds("a")).thenReturn(Set.of("g1", "g2"));
        when(gameService.getGame(any())).thenAnswer(call -> {
            rememberBets();
            return game(call.getArgument(0));
        });
        when(groupService.getGroup("a")).thenAnswer(call -> {
            rememberBets();
            return group();
        });
        mockGame("g1", tomorrow, false, Optional.empty());
        mockGame("g2", tomorrow, false, Optional.empty());
        mockGame("g3", tomorrow, false, Optional.empty());
    }

    private void rememberBets() {
        betsSeenByTheResponse.addAll(betLookup.getBetsByGameId("me", List.of("g1", "g2", "g3")).values());
    }

    private static BetGameRes game(String id) {
        return new BetGameRes(id, null, null, null, null, null, null, null);
    }

    private static GroupRes group() {
        return new GroupRes("a", null, null, null, null, null, null, null, null);
    }

    private void mockGame(String id, LocalDateTime timestamp, boolean isKnockout, Optional<Scoreline> result) {
        when(gameLookup.findGame(id))
                .thenReturn(Optional.of(new GameInfo(id, "a", timestamp, isKnockout, "sui", "sui", result)));
    }

    private static BetReq bet(Integer home, Integer guest, Integer joker) {
        return bet("g1", home, guest, joker);
    }

    private static BetReq bet(String game, Integer home, Integer guest, Integer joker) {
        return new BetReq(game, home, guest, joker);
    }

    @Test
    @DisplayName("uploadBet() - should store the user's bet and answer with the game that already shows it")
    void placesBet() {
        assertThat(service.uploadBet("g1", bet(2, 1, 2))).isEqualTo(game("g1"));

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
        assertThat(betsSeenByTheResponse).extracting(PlacedBet::scoreline).containsExactly(new Scoreline(2, 1));
        assertThat(betsSeenByTheResponse).extracting(PlacedBet::updatedAt).doesNotContainNull();
    }

    @Test
    @DisplayName("uploadBet() - should count a missing score as 0 and an unknown joker as 1")
    void completesBet() {
        service.uploadBet("g1", bet(null, 1, 7));

        assertThat(betsOf("me")).containsExactly("g1 0:1 x1");
    }

    @Test
    @DisplayName("uploadBet() - should replace the user's bet and leave the bets of other users alone")
    void replacesBet() {
        insertBet("me", "g1", 2, 1, 2);
        insertBet("other", "g1", 3, 3, 1);

        service.uploadBet("g1", bet(0, 0, 1));

        assertThat(betsOf("me")).containsExactly("g1 0:0 x1");
        assertThat(betsOf("other")).containsExactly("g1 3:3 x1");
        assertThat(betsSeenByTheResponse).extracting(PlacedBet::id).hasSize(1).doesNotContain("me-g1");
    }

    @Test
    @DisplayName("uploadBet() - should remove the user's bet when the goals are blank")
    void removesBet() {
        insertBet("me", "g1", 2, 1, 2);

        service.uploadBet("g1", bet(null, null, 1));

        assertThat(betsOf("me")).isEmpty();
        assertThat(betsSeenByTheResponse).isEmpty();
    }

    @Test
    @DisplayName("uploadBet() - should leave the bet untouched on negative goals, a missing joker or a game with a result")
    void skipsBet() {
        insertBet("me", "g1", 2, 1, 2);
        mockGame("g2", tomorrow, false, Optional.of(new Scoreline(2, 1)));

        service.uploadBet("g1", bet(-1, 1, 1));
        service.uploadBet("g1", bet(1, 1, null));
        service.uploadBet("g1", bet(null, null, null));
        service.uploadBet("g2", bet(1, 1, 1));

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("uploadBet() - should reject a game that has started, an unknown game and a missing login")
    void rejectsBet() {
        mockGame("g1", yesterday, false, Optional.empty());

        assertThatThrownBy(() -> service.uploadBet("g1", bet(1, 1, 1))).isInstanceOf(BetPlaceException.class)
                .hasMessage("Game g1 has already started")
                .extracting("displayMessage").isEqualTo("Dieses Spiel hat bereits begonnen");
        assertThatThrownBy(() -> service.uploadBet("x", bet(1, 1, 1))).isInstanceOf(NotFoundException.class)
                .hasMessage("Game x not found")
                .extracting("displayMessage").isEqualTo("Spiel 'x' nicht gefunden");

        SecurityHelper.mockNoLogin(authService);
        assertThatThrownBy(() -> service.uploadBet("x", bet(1, 1, 1))).isExactlyInstanceOf(NotLoggedInException.class);
    }

    @Test
    @DisplayName("uploadBet() - should reject a tie in a knockout group, even without a joker")
    void rejectsKnockoutTie() {
        mockGame("g1", tomorrow, true, Optional.empty());

        assertThatThrownBy(() -> service.uploadBet("g1", bet(1, 1, 1)))
                .isInstanceOf(KnockoutTieException.class)
                .hasMessage("Game g1 is in a knockout group and cannot end in a tie")
                .extracting("displayMessage")
                .isEqualTo("Spiel 'g1' ist in einer K.O.-Gruppe und kann nicht unentschieden enden");
        assertThatThrownBy(() -> service.uploadBet("g1", bet(null, 0, 1))).isInstanceOf(KnockoutTieException.class);
        assertThatThrownBy(() -> service.uploadBet("g1", bet(1, 1, null))).isInstanceOf(KnockoutTieException.class);
    }

    @Test
    @DisplayName("uploadBet() - should leave the bet untouched on negative goals in a knockout group, level ones included")
    void skipsNegativeKnockoutTie() {
        mockGame("g1", tomorrow, true, Optional.empty());
        insertBet("me", "g1", 2, 1, 2);

        service.uploadBet("g1", bet(-1, -1, 1));

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("uploadBet() - should keep the old bet when the response fails")
    void rollsBackWhenTheResponseFails() {
        insertBet("me", "g1", 2, 1, 2);
        when(gameService.getGame("g1")).thenThrow(new IllegalStateException("response failed"));

        assertThatThrownBy(() -> service.uploadBet("g1", bet(0, 3, 1))).hasMessage("response failed");

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("updateBets() - should place the valid bets on the active games of the group and answer with it")
    void placesBetsOfGroup() {
        GroupRes answer = service.updateBets(
                "a", List.of(bet("g1", 1, 0, 2), bet("g2", -1, 0, 1), bet("g3", 1, 0, 1))
        );

        assertThat(answer).isEqualTo(group());
        assertThat(betsOf("me")).containsExactly("g1 1:0 x2");
        assertThat(betsSeenByTheResponse).extracting(PlacedBet::gameId).containsExactly("g1");
    }

    @Test
    @DisplayName("updateBets() - should skip invalid bets before checking their game, and remove blank ones")
    void skipsInvalidBetsOfGroup() {
        mockGame("g1", yesterday, false, Optional.empty());
        insertBet("me", "g2", 2, 1, 2);

        service.updateBets(
                "a", List.of(
                        bet("g1", -1, 0, 1), bet("g1", 0, -1, 1), bet("g1", 1, 0, null), bet("g2", null, null, 1)
                )
        );

        assertThat(betsOf("me")).isEmpty();
    }

    @Test
    @DisplayName("updateBets() - should place none of the bets when one is on a game that has started")
    void placesNoBetOfGroupWhenOneGameHasStarted() {
        mockGame("g2", yesterday, false, Optional.empty());
        insertBet("me", "g1", 2, 1, 2);

        assertThatThrownBy(() -> service.updateBets("a", List.of(bet("g1", 1, 0, 1), bet("g2", 1, 0, 1))))
                .isInstanceOf(BetPlaceException.class)
                .hasMessage("Game g2 has already started")
                .extracting("displayMessage").isEqualTo("Eines der Spiele hat bereits begonnen.");

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("updateBets() - should place none of the bets when one is a knockout tie")
    void placesNoBetOfGroupWhenOneIsAKnockoutTie() {
        mockGame("g2", tomorrow, true, Optional.empty());

        assertThatThrownBy(() -> service.updateBets("a", List.of(bet("g1", 1, 0, 1), bet("g2", 1, 1, 1))))
                .isInstanceOf(KnockoutTieException.class)
                .extracting("displayMessage")
                .isEqualTo("Diese Gruppe ist eine K.O.-Phase. Spiele können nicht unentschieden enden.");

        assertThat(betsOf("me")).isEmpty();
    }

    @Test
    @DisplayName("updateBets() - should keep the old bets when the response fails")
    void rollsBackBetsOfGroupWhenTheResponseFails() {
        insertBet("me", "g1", 2, 1, 2);
        when(groupService.getGroup("a")).thenThrow(new IllegalStateException("response failed"));

        assertThatThrownBy(() -> service.updateBets("a", List.of(bet("g1", 0, 3, 1)))).hasMessage("response failed");

        assertThat(betsOf("me")).containsExactly("g1 2:1 x2");
    }

    @Test
    @DisplayName("updateBets() - should pass on that the group is unknown")
    void rejectsBetsOfUnknownGroup() {
        when(groupService.getActiveGameIds("x")).thenThrow(new NotFoundException("Group x not found", "x"));

        assertThatThrownBy(() -> service.updateBets("x", List.of())).hasMessage("Group x not found");
    }
}

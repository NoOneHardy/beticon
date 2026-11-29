package ch.no1hardy.service.bet.service;

import ch.no1hardy.service.bet.BetModuleTestBase;
import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.Scoreline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class BetLookupServiceTest extends BetModuleTestBase {
    @Autowired
    private BetLookup lookup;

    @BeforeEach
    void beforeEach() {
        insertBet("me", "g1", 2, 1, 3);
        insertBet("me", "g2", 0, 0, 2);
        insertBet("me", "g3", 0, 0, 2);
        insertBet("other", "g1", 1, 1, 2);
        delete("me-g3");
    }

    @Test
    @DisplayName("getBetsByGameId() - should give the user's own bets on the given games")
    void givesBetsByGameId() {
        LocalDateTime changed = LocalDateTime.of(2026, 6, 10, 10, 0);
        jdbcTemplate.update("update bet set updated_at = ?", changed);

        assertThat(lookup.getBetsByGameId("me", List.of("g1", "x")))
                .isEqualTo(Map.of("g1", new PlacedBet("me-g1", "g1", new Scoreline(2, 1), 3, changed)));
        assertThat(lookup.getBetsByGameId("me", List.of("g3"))).containsOnlyKeys("g3");
    }

    @Test
    @DisplayName("countActiveBets() - should leave out deleted bets and bets of other users")
    void countsActiveBets() {
        assertThat(lookup.countActiveBets("me")).isEqualTo(2);
    }

    @Test
    @DisplayName("getJokerQuota() - should take the limits from the settings and the jokers off the user's bets, deleted ones included")
    void givesJokerQuota() {
        assertThat(lookup.getJokerQuota(Optional.of("me"))).isEqualTo(new JokerQuota(8, 5, 10, 6));
        assertThat(lookup.getJokerQuota(Optional.empty())).isEqualTo(new JokerQuota(10, 6, 10, 6));
    }
}

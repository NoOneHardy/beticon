package ch.no1hardy.service.bet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BetPointsStoreTest extends BetModuleTestBase {
    @Autowired
    private BetPointsStore store;

    @BeforeEach
    void beforeEach() {
        insertBet("me", "g1", 2, 1, 3);
        insertBet("me", "g2", 0, 0, 1);
        insertBet("other", "g1", 1, 1, 1);
        insertBet("other", "g2", 1, 1, 1);
        jdbcTemplate.update("update bet set points = 7");
    }

    private Integer pointsOf(String betId) {
        return jdbcTemplate.queryForObject("select points from bet where id = ?", Integer.class, betId);
    }

    @Test
    @DisplayName("storePointsOrClear() - should store the points, clear missing ones and leave other bets alone")
    void storesPoints() {
        store.storePointsOrClear(List.of("me-g1", "me-g2"), Map.of("me-g1", 30, "other-g1", 1));

        assertThat(pointsOf("me-g1")).isEqualTo(30);
        assertThat(pointsOf("me-g2")).isNull();
        assertThat(pointsOf("other-g1")).isEqualTo(7);
    }

    @Test
    @DisplayName("sumPointsByUserId() - should count bets without points as 0 and deleted bets in full")
    void sumsPoints() {
        jdbcTemplate.update("update bet set points = null where id = 'me-g1'");
        delete("other-g1");

        assertThat(store.sumPointsByUserId(List.of("me", "other"))).isEqualTo(Map.of("me", 7, "other", 14));
    }

    @Test
    @DisplayName("sumPointsByUserId() - should give 0 to users without points or bets")
    void sumsNoPoints() {
        jdbcTemplate.update("update bet set points = null where user_id = 'me'");
        jdbcTemplate.update("delete from bet where user_id = 'other'");

        assertThat(store.sumPointsByUserId(List.of("me", "other"))).isEqualTo(Map.of("me", 0, "other", 0));
    }
}

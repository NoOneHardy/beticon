package ch.no1hardy.service.game.mapping;

import ch.no1hardy.service.game.service.GameResponseContext;
import ch.no1hardy.service.game.service.TeamResponseContext;
import ch.no1hardy.service.game.GameModuleTestBase;
import ch.no1hardy.service.game.web.BetRes;
import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.Scoreline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class GameMapperTest extends GameModuleTestBase {
    @Autowired
    private GameMapper gameMapper;

    private BetRes map(Map<String, BetPoints> points) {
        Game game = new Game();
        game.setId("game-1");
        PlacedBet bet = new PlacedBet("bet-1", "game-1", new Scoreline(2, 1), 2, null);
        GameResponseContext data = new GameResponseContext(
                new TeamResponseContext(Map.of(), List.of()), Map.of("game-1", bet), points
        );
        return gameMapper.toDto(game, data).bet();
    }

    @Test
    @DisplayName("toDto(Game) - should map points to null when the bet has no points breakdown")
    void toDto01() {
        BetRes res = map(Map.of());
        assertThat(res).isEqualTo(new BetRes("bet-1", "game-1", 2, 1, 2, null));
    }

    @Test
    @DisplayName("toDto(Game) - should map the awarded items, joker and total of a scored bet")
    void toDto02() {
        BetRes res = map(Map.of("bet-1", new BetPoints(5, 2, 2, 1, 2, 20)));
        assertThat(res.points().correctWinner()).isEqualTo(5);
        assertThat(res.points().correctGoalsHome()).isEqualTo(2);
        assertThat(res.points().correctGoalsGuest()).isEqualTo(2);
        assertThat(res.points().correctGoalsTotal()).isEqualTo(1);
        assertThat(res.points().joker()).isEqualTo(2);
        assertThat(res.points().total()).isEqualTo(20);
    }

    @Test
    @DisplayName("toDto(Game) - should map items that are not awarded to null and send the joker as-is")
    void toDto03() {
        BetRes res = map(Map.of("bet-1", new BetPoints(0, 0, 0, 0, 1, 0)));
        assertThat(res.points().correctWinner()).isNull();
        assertThat(res.points().correctGoalsHome()).isNull();
        assertThat(res.points().correctGoalsGuest()).isNull();
        assertThat(res.points().correctGoalsTotal()).isNull();
        assertThat(res.points().joker()).isEqualTo(1);
        assertThat(res.points().total()).isZero();
    }
}

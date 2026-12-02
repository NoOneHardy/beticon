package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.Score;
import ch.no1hardy.service.game.persistence.Group;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TeamResponseContextTest {
    @Test
    @DisplayName("previousGamesOf(String) - should return the games of the team only, home games first")
    void returnsGamesOfTeam() {
        Game guest = createGame("team-2", "team-1", false, true);
        Game home = createGame("team-1", "team-2", false, true);
        Game other = createGame("team-2", "team-3", false, true);

        assertThat(previousGames(guest, home, other)).containsExactly(home, guest);
    }

    @Test
    @DisplayName("previousGamesOf(String) - should leave out knockout games with a result")
    void leavesOutKnockoutGames() {
        assertThat(previousGames(createGame("team-1", "team-2", true, true))).isEmpty();
    }

    @Test
    @DisplayName("previousGamesOf(String) - should leave out group phase games without a result")
    void leavesOutGamesWithoutResult() {
        assertThat(previousGames(createGame("team-2", "team-1", false, false))).isEmpty();
    }

    @Test
    @DisplayName("previousGamesOf(String) - should leave out knockout games without a result")
    void leavesOutKnockoutGamesWithoutResult() {
        assertThat(previousGames(createGame("team-2", "team-1", true, false))).isEmpty();
    }

    private List<Game> previousGames(Game... games) {
        return new TeamResponseContext(Map.of(), List.of(games)).previousGamesOf("team-1");
    }

    private Game createGame(String home, String guest, boolean isKnockout, boolean hasResult) {
        Group group = new Group();
        group.setIsKnockout(isKnockout);

        Game game = new Game();
        game.setGroup(group);
        game.setTeamHomeId(home);
        game.setTeamGuestId(guest);
        if (hasResult) game.setResult(new Score());

        return game;
    }
}

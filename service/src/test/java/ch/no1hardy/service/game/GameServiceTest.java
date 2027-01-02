package ch.no1hardy.service.game;

import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.persistence.GameRepository;
import ch.no1hardy.service.game.persistence.Score;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

public class GameServiceTest extends GameModuleTestBase {
    @Autowired
    private GameService service;

    @MockitoBean
    private GameRepository repository;

    @BeforeEach
    void beforeEach() {
        SecurityHelper.mockUserLogin(authService, "user-1");
    }

    private Game game(String id, LocalDateTime kickoff) {
        Game game = GameHelper.createGame(id);
        game.setTimestamp(kickoff);
        return game;
    }

    private Game withResult(Game game) {
        Score score = GameHelper.createScore(game.getId() + "-score", game, 1, 2);
        score.setCreatedAt(LocalDateTime.now());
        score.setUpdatedAt(LocalDateTime.now());
        return game;
    }

    private Game deleted(Game game) {
        game.delete();
        return game;
    }

    @Test
    @DisplayName("getNextGames(), getGamesInPlay(), getLatestResults() - should leave out deleted games")
    void leavesOutDeletedGames() {
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1);
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        when(repository.findAll()).thenReturn(
                List.of(
                        deleted(game("next", tomorrow)),
                        deleted(game("in-play", yesterday)),
                        deleted(withResult(game("over", yesterday)))
                )
        );

        assertThat(service.getNextGames().games()).isEmpty();
        assertThat(service.getGamesInPlay()).isEmpty();
        assertThat(service.getLatestResults().games()).isEmpty();
    }

    @Test
    @DisplayName("getNextGames(), getGamesInPlay() - should treat a game with a deleted result as one without a result")
    void ignoresDeletedResults() {
        Game next = withResult(game("next", LocalDateTime.now().plusDays(1)));
        Game inPlay = withResult(game("in-play", LocalDateTime.now().minusDays(1)));
        next.getResult().delete();
        inPlay.getResult().delete();
        when(repository.findAll()).thenReturn(List.of(next, inPlay));

        assertThat(service.getNextGames().games()).extracting(BetGameRes::id).containsExactly("next");
        assertThat(service.getGamesInPlay()).extracting(BetGameRes::id).containsExactly("in-play");
        assertThat(service.getLatestResults().games()).isEmpty();
    }
}

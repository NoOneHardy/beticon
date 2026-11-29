package ch.no1hardy.service;

import ch.no1hardy.service.model.game.Scoreline;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.Score;

public abstract class GameHelper {
    public static Game createGame(String id) {
        Game game = new Game();
        game.setId(id);
        return game;
    }

    public static Score createScore(String id, Game game, int guestScore, int homeScore) {
        Score score = new Score();
        score.setId(id);
        score.setGame(game);
        score.setScoreline(new Scoreline(homeScore, guestScore));
        game.setResult(score);
        return score;
    }
}

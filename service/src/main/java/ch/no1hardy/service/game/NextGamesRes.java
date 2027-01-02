package ch.no1hardy.service.game;

import java.util.List;

public record NextGamesRes(List<BetGameRes> games, int furtherOpenGames) {
}

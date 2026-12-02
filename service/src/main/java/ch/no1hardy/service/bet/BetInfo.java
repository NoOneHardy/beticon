package ch.no1hardy.service.bet;

import ch.no1hardy.service.game.Scoreline;

public record BetInfo(String id, String userId, String gameId, Scoreline scoreline, Integer joker) {
}

package ch.no1hardy.service.game.service;

import ch.no1hardy.service.game.BetPoints;
import ch.no1hardy.service.game.persistence.Game;
import ch.no1hardy.service.game.PlacedBet;

import java.util.Map;

public record GameResponseContext(
        TeamResponseContext teams,
        Map<String, PlacedBet> betsByGameId,
        Map<String, BetPoints> pointsByBetId
) {
    public PlacedBet betOn(Game game) {
        return betsByGameId.get(game.getId());
    }

    public BetPoints pointsOf(PlacedBet bet) {
        return pointsByBetId.get(bet.id());
    }
}

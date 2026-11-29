package ch.no1hardy.service.mapper;

import ch.no1hardy.service.model.game.BetPoints;
import ch.no1hardy.service.model.game.Game;
import ch.no1hardy.service.model.game.PlacedBet;

import java.util.Map;

/**
 * What the Games being mapped need from other modules, loaded at once.
 */
public record GameData(GameTeams teams, Map<String, PlacedBet> betsByGameId, Map<String, BetPoints> pointsByBetId) {
    PlacedBet betOn(Game game) {
        return betsByGameId.get(game.getId());
    }

    BetPoints pointsOf(PlacedBet bet) {
        return pointsByBetId.get(bet.id());
    }
}

package ch.no1hardy.service;

import ch.no1hardy.service.model.game.Bet;
import ch.no1hardy.service.model.game.Scoreline;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.shared.helper.ListHelper;

public abstract class BetHelper {
    public static Bet createBet(String id, User user, String gameId, int guestScore, int homeScore) {
        return createBet(id, user, gameId, guestScore, homeScore, 1);
    }

    public static Bet createBet(String id, User user, String gameId, int guestScore, int homeScore, int joker) {
        Bet bet = new Bet();
        bet.setId(id);
        bet.setUser(user);
        bet.setGameId(gameId);
        bet.setScoreline(new Scoreline(homeScore, guestScore));
        bet.setJoker(joker);
        user.setBets(ListHelper.add(user.getBets(), bet));
        return bet;
    }
}

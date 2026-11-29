package ch.no1hardy.service.front.game;

import ch.no1hardy.service.model.game.Scoreline;

public record BetReq(
        String game,
        Integer scoreTeamHome,
        Integer scoreTeamGuest,
        Integer joker
) {
    public boolean isValid() {
        return (scoreTeamHome == null || scoreTeamHome >= 0) &&
                (scoreTeamGuest == null || scoreTeamGuest >= 0) &&
                joker != null;
    }

    public boolean isNull() {
        return scoreTeamHome == null && scoreTeamGuest == null;
    }

    public boolean isTie() {
        return !isNull() && scoreline().isTie();
    }

    /**
     * @return the goals as a Scoreline, a missing score counted as 0; null when both are missing
     */
    public Scoreline scoreline() {
        if (isNull()) return null;
        return new Scoreline(
                scoreTeamHome == null ? 0 : scoreTeamHome,
                scoreTeamGuest == null ? 0 : scoreTeamGuest
        );
    }

    /**
     * @return the Joker, 1 when it is outside 1 to 3; null when it is missing
     */
    public Integer normalizedJoker() {
        if (joker == null) return null;
        return joker > 3 || joker < 1 ? Integer.valueOf(1) : joker;
    }
}

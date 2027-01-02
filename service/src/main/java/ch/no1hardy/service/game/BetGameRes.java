package ch.no1hardy.service.game;

import ch.no1hardy.service.game.web.BetRes;
import ch.no1hardy.service.game.web.ExtendedTeamRes;
import ch.no1hardy.service.game.web.ScoreRes;
import java.time.LocalDateTime;

public record BetGameRes(
        String id,
        LocalDateTime timestamp,
        ExtendedTeamRes teamHome,
        ExtendedTeamRes teamGuest,
        ScoreRes result,
        BetRes bet,
        String groupId,
        String groupName
) {
    public int earnedPoints() {
        return bet == null || bet.points() == null ? 0 : bet.points().total();
    }
}

package ch.no1hardy.service.bet;

import ch.no1hardy.service.game.BetLookup;
import ch.no1hardy.service.game.GameLookup;
import ch.no1hardy.service.game.JokerQuota;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class JokerStatusService {
    private static final int SPARE_GAMES_BEFORE_WARNING = 5;

    private final BetLookup betLookup;
    private final GameLookup gameLookup;

    public JokerStatusRes getStatus(String userId) {
        JokerQuota quota = betLookup.getJokerQuota(Optional.of(userId));
        int unusedJokers = quota.remainingDoubleJokers() + quota.remainingTripleJokers();
        int gamesLeft = gameLookup.countGroupStageGamesOpenForBetting();

        return new JokerStatusRes(
                quota, gamesLeft, unusedJokers > 0 && gamesLeft <= unusedJokers + SPARE_GAMES_BEFORE_WARNING
        );
    }
}

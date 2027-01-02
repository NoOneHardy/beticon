package ch.no1hardy.service.dashboard.service;

import ch.no1hardy.service.dashboard.config.ParticipationProperties;
import ch.no1hardy.service.dashboard.web.JackpotRes;
import ch.no1hardy.service.dashboard.web.PaidPlaceRes;
import ch.no1hardy.service.dashboard.web.WinnerRes;
import ch.no1hardy.service.leaderboard.RankingRes;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

@Service
@AllArgsConstructor
public class JackpotService {
    private final ParticipationProperties participation;

    public JackpotRes getOpenJackpot(int players) {
        return getJackpot(players, place -> Optional.empty());
    }

    public JackpotRes getWonJackpot(List<RankingRes> finalLeaderboard, String userId) {
        return getJackpot(
                finalLeaderboard.size(),
                place -> finalLeaderboard.stream().skip(place - 1L).findFirst()
                        .map(winner -> new WinnerRes(winner.username(), winner.id().equals(userId)))
        );
    }

    private JackpotRes getJackpot(int players, IntFunction<Optional<WinnerRes>> winnerOfPlace) {
        int amount = players * participation.fee();
        List<Integer> shares = participation.payoutShares();
        List<PaidPlaceRes> paidPlaces = IntStream.rangeClosed(1, shares.size())
                .mapToObj(place -> {
                    int share = shares.get(place - 1);
                    return new PaidPlaceRes(place, share, percentOf(amount, share), winnerOfPlace.apply(place));
                })
                .toList();
        return new JackpotRes(amount, players, participation.fee(), paidPlaces);
    }

    private static BigDecimal percentOf(int amount, int percent) {
        return BigDecimal.valueOf((long) amount * percent, 2);
    }
}

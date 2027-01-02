package ch.no1hardy.service.dashboard.web;

import java.util.List;

public record HomeRes(
        int jackpot,
        int players,
        int games,
        List<Integer> payoutShares
) {
}

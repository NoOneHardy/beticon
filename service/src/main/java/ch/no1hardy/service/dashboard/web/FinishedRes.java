package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.game.BetGameRes;

import java.util.Optional;

public record FinishedRes(Optional<BetGameRes> bestBet, int betsPlaced, int games) {
}

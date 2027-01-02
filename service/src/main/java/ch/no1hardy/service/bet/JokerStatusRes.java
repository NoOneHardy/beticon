package ch.no1hardy.service.bet;

import ch.no1hardy.service.game.JokerQuota;

public record JokerStatusRes(JokerQuota quota, int groupStageGamesOpenForBetting, boolean isRunningOut) {
}

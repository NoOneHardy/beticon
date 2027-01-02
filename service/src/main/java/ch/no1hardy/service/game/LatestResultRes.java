package ch.no1hardy.service.game;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record LatestResultRes(@JsonUnwrapped BetGameRes game, boolean isModified) {
}

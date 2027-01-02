package ch.no1hardy.service.game;

import java.util.List;

public record LatestResultsRes(int points, List<LatestResultRes> games) {
}

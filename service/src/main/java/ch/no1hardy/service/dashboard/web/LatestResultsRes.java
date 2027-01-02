package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.game.LatestResultRes;

import java.util.List;

public record LatestResultsRes(int points, List<LatestResultRes> games) {
}

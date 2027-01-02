package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.scoring.ScoringStatistics;

public record StatisticsRes(ScoringStatistics mine, ScoringStatistics average) {
}

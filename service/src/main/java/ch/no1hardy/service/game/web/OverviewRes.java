package ch.no1hardy.service.game.web;

import java.util.List;

public record OverviewRes(
        Double percentage,
        Double percentageResult,
        List<CardGroupRes> groups
) {
}

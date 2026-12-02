package ch.no1hardy.service.scoring.web;

public record PointsChangeRes(
        String userId,
        String username,
        Integer oldPoints,
        Integer newPoints
) {
}

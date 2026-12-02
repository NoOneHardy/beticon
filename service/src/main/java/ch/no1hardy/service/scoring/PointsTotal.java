package ch.no1hardy.service.scoring;

public record PointsTotal(int total, Integer lastReviewed) {
    public static final PointsTotal NONE = new PointsTotal(0, 0);
}

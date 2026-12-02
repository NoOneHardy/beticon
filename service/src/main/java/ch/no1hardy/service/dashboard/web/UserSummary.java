package ch.no1hardy.service.dashboard.web;

public record UserSummary(
        Integer points,
        Integer ranking,
        Double percentage,
        Boolean isConfirmed
) {
}

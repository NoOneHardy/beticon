package ch.no1hardy.service.game.web;

public record GroupOptionRes(
        String id,
        String name,
        Boolean isKnockout,
        Integer order,
        String thumbnail
) {
}

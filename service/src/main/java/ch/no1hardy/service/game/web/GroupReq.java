package ch.no1hardy.service.game.web;

public record GroupReq(
        String name,
        Boolean isKnockout,
        Integer order,
        String thumbnail
) {
}

package ch.no1hardy.service.auth.web;

public record LoginReq(
        String username,
        String password
) {
}

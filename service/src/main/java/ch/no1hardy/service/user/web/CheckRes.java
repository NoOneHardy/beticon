package ch.no1hardy.service.user.web;

public record CheckRes(
        Boolean isUsernameAvailable,
        Boolean isEmailAvailable
) {
}

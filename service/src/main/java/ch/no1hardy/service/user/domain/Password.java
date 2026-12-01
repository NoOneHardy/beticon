package ch.no1hardy.service.user.domain;

public record Password(String value) {
    public Password {
        Length.check(8, 50, value, "password", "Passwort");
    }
}

package ch.no1hardy.service.user.domain;

public record Password(String value) {
    public Password {
        LengthCheck.run(8, 50, value, "password", "Passwort");
    }
}

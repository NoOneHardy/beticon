package ch.no1hardy.service.user.domain;

public record Firstname(String value) {
    public Firstname {
        LengthCheck.run(2, 25, value, "firstname", "Vorname");
    }
}

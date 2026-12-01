package ch.no1hardy.service.user.domain;

public record Lastname(String value) {
    public Lastname {
        Length.check(2, 25, value, "lastname", "Nachname");
    }
}

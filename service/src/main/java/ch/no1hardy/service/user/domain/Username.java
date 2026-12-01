package ch.no1hardy.service.user.domain;

public record Username(String value) {
    public Username {
        LengthCheck.run(5, 25, value, "username", "Benutzername");
    }
}

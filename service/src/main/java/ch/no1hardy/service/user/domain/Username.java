package ch.no1hardy.service.user.domain;

public record Username(String value) {
    public Username {
        Length.check(5, 25, value, "username", "Benutzername");
    }
}

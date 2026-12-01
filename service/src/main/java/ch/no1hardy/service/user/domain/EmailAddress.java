package ch.no1hardy.service.user.domain;

import java.util.regex.Pattern;

public record EmailAddress(String value) {
    private static final Pattern PATTERN = Pattern
            .compile("^[A-Za-z0-9-._]+@([A-Za-z0-9-]+\\.)+[A-Za-z0-9-]{2,}$");

    public EmailAddress {
        LengthCheck.run(5, 50, value, "email", "Email");

        if (!PATTERN.matcher(value).matches()) {
            throw new UserValidationException("Invalid email format", "Ungültiges Email-Format");
        }
    }
}

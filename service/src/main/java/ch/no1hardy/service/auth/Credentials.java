package ch.no1hardy.service.auth;

public record Credentials(
        String userId,
        String passwordHash,
        String role
) {
}

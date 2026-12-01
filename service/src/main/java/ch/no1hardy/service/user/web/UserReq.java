package ch.no1hardy.service.user.web;

public record UserReq(
        String username,
        String password,
        String email,
        String firstname,
        String lastname,
        String avatar,
        PasswordChange passwordChange
) {
    public record PasswordChange(String password, String currentPassword) {
    }
}

package ch.no1hardy.service.user.web;

public record ResetPasswordReq(
        String code,
        String newPassword
) {
}

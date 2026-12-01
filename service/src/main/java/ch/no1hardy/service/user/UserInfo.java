package ch.no1hardy.service.user;

public record UserInfo(
        String id,
        String username,
        String avatarUrl,
        boolean isConfirmed,
        boolean isApproved,
        boolean isDenied
) {
}

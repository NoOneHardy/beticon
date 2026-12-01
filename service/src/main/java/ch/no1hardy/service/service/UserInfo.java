package ch.no1hardy.service.service;

public record UserInfo(
        String id,
        String username,
        String avatarUrl,
        boolean isConfirmed,
        boolean isApproved,
        boolean isDenied
) {
}

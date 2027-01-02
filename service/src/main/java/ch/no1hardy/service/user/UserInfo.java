package ch.no1hardy.service.user;

import java.util.Optional;

public record UserInfo(
        String id,
        String username,
        Optional<String> avatarUrl,
        boolean isConfirmed,
        boolean isApproved,
        boolean isDenied,
        boolean isAdmin
) {
}

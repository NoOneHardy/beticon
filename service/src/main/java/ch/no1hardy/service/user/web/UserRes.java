package ch.no1hardy.service.user.web;

import ch.no1hardy.service.user.domain.Role;
import ch.no1hardy.service.user.domain.UserApplicationStatus;

import java.time.LocalDateTime;

public record UserRes(
        String id,
        String username,
        String email,
        String firstname,
        String lastname,
        Integer points,
        Integer lastReviewedPoints,
        String avatarUrl,
        Role role,
        LocalDateTime applicationReviewedAt,
        LocalDateTime emailVerifiedAt,
        UserApplicationStatus userApplicationStatus
) {
}

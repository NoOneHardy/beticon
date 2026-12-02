package ch.no1hardy.service.shared.error;

import java.time.LocalDateTime;

public record ApiError(
        String message,
        String displayMessage,
        Integer status,
        LocalDateTime timestamp
) {
}

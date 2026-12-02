package ch.no1hardy.service.notification;

import java.util.Collection;

public record NotificationMessage(
        Collection<String> recipientIds,
        NotificationType type,
        String title,
        String content,
        String route
) {
}

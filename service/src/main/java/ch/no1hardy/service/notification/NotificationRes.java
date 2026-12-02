package ch.no1hardy.service.notification;

public record NotificationRes(
        String id,
        String title,
        String content,
        String route,
        NotificationType type
) {
}

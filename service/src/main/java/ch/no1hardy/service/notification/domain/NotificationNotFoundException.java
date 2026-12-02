package ch.no1hardy.service.notification.domain;

import ch.no1hardy.service.shared.error.NotFoundException;

public class NotificationNotFoundException extends NotFoundException {
    public NotificationNotFoundException(String id) {
        super(
                "Notification with id '" + id + "' not found.",
                "Benachrichtigung nicht gefunden."
        );
    }
}

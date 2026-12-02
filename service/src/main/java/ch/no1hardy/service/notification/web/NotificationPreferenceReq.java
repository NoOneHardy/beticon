package ch.no1hardy.service.notification.web;

import ch.no1hardy.service.notification.domain.Channel;
import ch.no1hardy.service.notification.NotificationType;

public record NotificationPreferenceReq(
        NotificationType type,
        Channel channel,
        boolean selected
) {
}

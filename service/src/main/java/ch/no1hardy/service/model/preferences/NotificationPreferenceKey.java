package ch.no1hardy.service.model.preferences;

import ch.no1hardy.service.model.notification.Channel;
import ch.no1hardy.service.model.notification.NotificationType;

public record NotificationPreferenceKey(Channel channel, NotificationType type) {
    public String storeKey() {
        return "notifications." + channel + "." + type;
    }
}

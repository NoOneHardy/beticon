package ch.no1hardy.service.notification.domain;

import ch.no1hardy.service.notification.NotificationType;

import java.util.List;

public record NotificationPreferenceKey(Channel channel, NotificationType type) {
    public static final List<NotificationPreferenceKey> OFFERED = List.of(
            new NotificationPreferenceKey(Channel.IN_APP, NotificationType.NEW_GAME),
            new NotificationPreferenceKey(Channel.IN_APP, NotificationType.NEW_RESULT),
            new NotificationPreferenceKey(Channel.IN_APP, NotificationType.RANKING_UPDATE)
    );

    public String storeKey() {
        return "notifications." + channel + "." + type;
    }

    public boolean isOffered() {
        return OFFERED.contains(this);
    }
}

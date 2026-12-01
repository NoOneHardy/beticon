package ch.no1hardy.service.notification.service;

import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.NotificationsChanged;
import ch.no1hardy.service.notification.domain.Channel;
import ch.no1hardy.service.notification.persistence.Notification;
import ch.no1hardy.service.notification.persistence.NotificationRepository;
import lombok.AllArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Stream;

@Service
@AllArgsConstructor
public class NotificationDelivery {
    private final NotificationRepository repository;
    private final NotificationPreferenceService preferenceService;
    private final ApplicationEventPublisher eventPublisher;

    public void deliver(List<NotificationMessage> messages) {
        // one saveAll, so a failed delivery stores nothing
        repository.saveAll(messages.stream().flatMap(this::toNotifications).toList());
        eventPublisher.publishEvent(new NotificationsChanged());
    }

    private Stream<Notification> toNotifications(NotificationMessage message) {
        return message.recipientIds().stream()
                .filter(userId -> !preferenceService.hasDisabled(userId, Channel.IN_APP, message.type()))
                .map(
                        userId -> Notification.builder()
                                .type(message.type())
                                .title(message.title())
                                .content(message.content())
                                .route(message.route())
                                .userId(userId)
                                .build()
                );
    }
}

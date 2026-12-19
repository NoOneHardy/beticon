package ch.no1hardy.service.notification.service;

import ch.no1hardy.service.notification.NotificationMessage;
import ch.no1hardy.service.notification.domain.Channel;
import ch.no1hardy.service.notification.persistence.Notification;
import ch.no1hardy.service.notification.persistence.NotificationRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@AllArgsConstructor
public class NotificationDelivery {
    private final NotificationRepository repository;
    private final NotificationPreferenceService preferenceService;

    @Transactional
    public void store(List<NotificationMessage> messages) {
        repository.saveAll(messages.stream().flatMap(this::toNotifications).toList());
    }

    @Transactional
    public void deleteByReference(String reference) {
        repository.deleteByReference(reference);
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
                                .reference(message.reference().orElse(null))
                                .build()
                );
    }
}

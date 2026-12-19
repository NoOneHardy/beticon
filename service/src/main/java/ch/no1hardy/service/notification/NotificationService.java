package ch.no1hardy.service.notification;

import ch.no1hardy.service.notification.domain.NotificationNotFoundException;
import ch.no1hardy.service.notification.mapping.NotificationMapper;
import ch.no1hardy.service.notification.persistence.Notification;
import ch.no1hardy.service.notification.persistence.NotificationRepository;
import ch.no1hardy.service.notification.service.AfterCommit;
import ch.no1hardy.service.notification.service.NotificationDelivery;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class NotificationService {
    private static final Limit LATEST = Limit.of(5);

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final NotificationDelivery delivery;
    private final AfterCommit afterCommit;

    public void send(List<NotificationMessage> messages) {
        afterCommit.run(() -> delivery.store(messages));
    }

    public void sendOrLogFailure(List<NotificationMessage> messages) {
        afterCommit.run(() -> {
            try {
                delivery.store(messages);
            } catch (RuntimeException e) {
                log.error("Sending notifications failed: {}", messages, e);
            }
        });
    }

    public void withdrawOrLogFailure(String reference) {
        afterCommit.run(() -> {
            try {
                delivery.deleteByReference(reference);
            } catch (RuntimeException e) {
                log.error("Withdrawing the notifications with reference {} failed", reference, e);
            }
        });
    }

    public List<NotificationRes> getLatestUnread(String userId) {
        return mapper.toDto(repository.findLatestUnread(userId, LATEST));
    }

    @Transactional
    public void markNotificationAsRead(String id) {
        Notification notification = repository.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
        notification.setIsRead(true);
        repository.save(notification);
    }
}

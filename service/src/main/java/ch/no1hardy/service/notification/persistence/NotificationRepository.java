package ch.no1hardy.service.notification.persistence;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;

public interface NotificationRepository extends ListCrudRepository<Notification, String> {
    @Query("SELECT n FROM Notification n WHERE n.userId = :userId AND n.isRead = false ORDER BY n.createdAt DESC")
    List<Notification> findLatestUnread(String userId, Limit limit);
}

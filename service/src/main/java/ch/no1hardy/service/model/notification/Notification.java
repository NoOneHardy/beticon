package ch.no1hardy.service.model.notification;

import ch.no1hardy.service.shared.persistence.BaseEntity;
import ch.no1hardy.service.model.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "notification")
@Data
@Builder
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class Notification extends BaseEntity {
    /**
     * The title of the notification.
     */
    private String title;

    /**
     * The content of the notification.
     */
    private String content;

    /**
     * The route to navigate to when the notification is clicked.
     */
    private String route;

    /**
     * The type of the notification
     */
    @Enumerated(EnumType.STRING)
    private NotificationType type;

    /**
     * Whether the notification has been read by the user.
     */
    @Builder.Default
    private Boolean isRead = false;

    /**
     * The user who receives the notification.
     */
    @ManyToOne
    private User user;

    public Boolean isUnread() {
        return isRead != null && !isRead;
    }
}

package ch.no1hardy.service.model.preferences;

import ch.no1hardy.service.front.preferences.NotificationPreferenceReq;
import ch.no1hardy.service.shared.persistence.BaseEntity;
import ch.no1hardy.service.model.notification.Channel;
import ch.no1hardy.service.model.notification.NotificationType;
import ch.no1hardy.service.model.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Entity
@Table(name = "notification_preference")
@EqualsAndHashCode(callSuper = false)
public class NotificationPreference extends BaseEntity {
    @ManyToOne
    private User user;
    private NotificationType type;
    private Channel channel;
    private boolean selected = true;

    public boolean compareToReq(NotificationPreferenceReq other) {
        return type.equals(other.type())
                && channel.equals(other.channel());
    }
}

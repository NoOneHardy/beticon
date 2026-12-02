package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.config.GlobalKey;
import ch.no1hardy.service.front.GlobalData;
import ch.no1hardy.service.notification.NotificationRes;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.notification.NotificationsChanged;
import lombok.AllArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class GlobalDataService {
    private final AuthService authService;
    private final NotificationService notificationService;

    private GlobalData createGlobalData() {
        List<NotificationRes> notifications = authService.getLoggedInUserId()
                .map(notificationService::getLatestUnread)
                .orElseGet(List::of);

        return new GlobalData(UUID.randomUUID().toString(), notifications);
    }

    @EventListener(NotificationsChanged.class)
    public void updateGlobalData() {
        GlobalData globalData = createGlobalData();

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();

        if (attributes != null) {
            attributes.setAttribute(GlobalKey.GLOBAL_DATA.getKey(), globalData, RequestAttributes.SCOPE_REQUEST);
        }
    }
}

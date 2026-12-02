package ch.no1hardy.service.envelope.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.envelope.web.GlobalData;
import ch.no1hardy.service.notification.NotificationRes;
import ch.no1hardy.service.notification.NotificationService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class GlobalDataService {
    private final AuthService authService;
    private final NotificationService notificationService;

    public GlobalData createGlobalData() {
        List<NotificationRes> notifications = authService.getLoggedInUserId()
                .map(notificationService::getLatestUnread)
                .orElseGet(List::of);

        return new GlobalData(UUID.randomUUID().toString(), notifications);
    }
}

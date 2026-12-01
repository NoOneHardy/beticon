package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.config.GlobalKey;
import ch.no1hardy.service.front.GlobalData;
import ch.no1hardy.service.mapper.NotificationMapper;
import ch.no1hardy.service.model.notification.Notification;
import ch.no1hardy.service.model.notification.NotificationRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class GlobalDataService {
    private final AuthService authService;
    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    private GlobalData createGlobalData() {
        List<Notification> notifications = authService.getLoggedInUserId()
                .map(userId -> notificationRepository.findLatestUnread(userId, Limit.of(5)))
                .orElseGet(List::of);

        return new GlobalData(UUID.randomUUID().toString(), notificationMapper.toDto(notifications));
    }

    public void updateGlobalData() {
        GlobalData globalData = createGlobalData();

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();

        if (attributes != null) {
            attributes.setAttribute(GlobalKey.GLOBAL_DATA.getKey(), globalData, RequestAttributes.SCOPE_REQUEST);
        }
    }
}

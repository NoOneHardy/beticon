package ch.no1hardy.service.notification.web;

import ch.no1hardy.service.notification.NotificationService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@AllArgsConstructor
public class NotificationController {
    private final NotificationService service;

    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/notification/{id}")
    public boolean deleteNotification(@PathVariable String id) {
        log.info("DELETE /notification/{}", id);
        service.markNotificationAsRead(id);
        return true;
    }
}

package ch.no1hardy.service.notification.web;

import ch.no1hardy.service.notification.service.NotificationPreferenceService;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/preferences")
@AllArgsConstructor
public class NotificationPreferenceController {
    private final NotificationPreferenceService service;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/notifications")
    public Optional<List<NotificationPreferenceRes>> getNotificationPreferences() {
        return service.getNotificationPrefs();
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping("/notifications")
    public Optional<List<NotificationPreferenceRes>> updateNotificationPreferences(
            @RequestBody List<NotificationPreferenceReq> prefs
    ) {
        return service.updateNotificationPrefs(prefs);
    }
}

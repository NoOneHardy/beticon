package ch.no1hardy.service.notification.service;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.notification.NotificationType;
import ch.no1hardy.service.notification.domain.Channel;
import ch.no1hardy.service.notification.domain.NotificationPreferenceKey;
import ch.no1hardy.service.notification.web.NotificationPreferenceReq;
import ch.no1hardy.service.notification.web.NotificationPreferenceRes;
import ch.no1hardy.service.preferences.PreferenceStore;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@AllArgsConstructor
public class NotificationPreferenceService {
    private static final String SELECTED = String.valueOf(true);

    private final AuthService authService;
    private final PreferenceStore store;

    @Transactional
    public Optional<List<NotificationPreferenceRes>> getNotificationPrefs() {
        return authService.getLoggedInUserId().map(this::ensurePreferences);
    }

    // put reads the keys again and must see the ones another request has stored since the first read
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Optional<List<NotificationPreferenceRes>> updateNotificationPrefs(List<NotificationPreferenceReq> prefs) {
        return authService.getLoggedInUserId().map(userId -> {
            ensurePreferences(userId);
            store.put(userId, offeredValues(prefs));
            return ensurePreferences(userId);
        });
    }

    boolean hasDisabled(String userId, Channel channel, NotificationType type) {
        if (!new NotificationPreferenceKey(channel, type).isOffered()) return false;

        return ensurePreferences(userId).stream()
                .filter(pref -> pref.channel() == channel && pref.type() == type)
                .anyMatch(pref -> !pref.selected());
    }

    private List<NotificationPreferenceRes> ensurePreferences(String userId) {
        List<NotificationPreferenceKey> keys = NotificationPreferenceKey.OFFERED;
        Map<String, String> stored = store
                .getValues(userId, keys.stream().map(NotificationPreferenceKey::storeKey).toList());

        Predicate<NotificationPreferenceKey> isStored = key -> stored.containsKey(key.storeKey());
        List<NotificationPreferenceKey> missing = keys.stream().filter(Predicate.not(isStored)).toList();
        if (!missing.isEmpty()) {
            store.putMissing(
                    userId, missing.stream()
                            .collect(Collectors.toMap(NotificationPreferenceKey::storeKey, key -> SELECTED))
            );
        }

        return Stream.concat(keys.stream().filter(isStored), missing.stream())
                .map(
                        key -> new NotificationPreferenceRes(
                                key.type(), key.channel(),
                                Boolean.parseBoolean(stored.getOrDefault(key.storeKey(), SELECTED))
                        )
                )
                .toList();
    }

    private Map<String, String> offeredValues(List<NotificationPreferenceReq> prefs) {
        Map<String, String> values = new HashMap<>();
        for (NotificationPreferenceReq pref : prefs) {
            NotificationPreferenceKey key = new NotificationPreferenceKey(pref.channel(), pref.type());
            if (key.isOffered()) values.put(key.storeKey(), String.valueOf(pref.selected()));
        }
        return values;
    }
}

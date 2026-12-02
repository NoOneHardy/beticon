package ch.no1hardy.service.service;

import ch.no1hardy.service.front.preferences.NotificationPreferenceReq;
import ch.no1hardy.service.front.preferences.NotificationPreferenceRes;
import ch.no1hardy.service.model.notification.Channel;
import ch.no1hardy.service.model.notification.NotificationType;
import ch.no1hardy.service.model.preferences.NotificationPreferenceKey;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.preferences.PreferenceStore;
import ch.no1hardy.service.provider.PreferenceKeyProvider;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@AllArgsConstructor
public class PreferencesService {
    private static final String SELECTED = String.valueOf(true);

    private final CurrentUserService currentUserService;
    private final PreferenceStore store;
    private final PreferenceKeyProvider preferenceKeyProvider;

    public Optional<List<NotificationPreferenceRes>> getNotificationPrefs() {
        return currentUserService.getLoggedInUser().map(this::ensureNotificationPrefs);
    }

    private List<NotificationPreferenceRes> ensureNotificationPrefs(User user) {
        List<NotificationPreferenceKey> keys = preferenceKeyProvider.getNotificationPreferenceKeys();
        Map<String, String> stored = store
                .getValues(user.getId(), keys.stream().map(NotificationPreferenceKey::storeKey).toList());

        Predicate<NotificationPreferenceKey> isStored = key -> stored.containsKey(key.storeKey());
        List<NotificationPreferenceKey> missing = keys.stream().filter(Predicate.not(isStored)).toList();
        if (!missing.isEmpty()) {
            store.putMissing(
                    user.getId(), missing.stream()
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

    public boolean hasDisabledNotification(User user, Channel channel, NotificationType type) {
        return ensureNotificationPrefs(user).stream()
                .filter(pref -> pref.channel() == channel && pref.type() == type)
                .anyMatch(pref -> !pref.selected());
    }

    public Optional<List<NotificationPreferenceRes>> updateNotificationPrefs(List<NotificationPreferenceReq> prefs) {
        currentUserService.getLoggedInUser().ifPresent(user -> {
            ensureNotificationPrefs(user);
            store.put(user.getId(), offeredValues(prefs));
        });
        return getNotificationPrefs();
    }

    private Map<String, String> offeredValues(List<NotificationPreferenceReq> prefs) {
        List<NotificationPreferenceKey> offered = preferenceKeyProvider.getNotificationPreferenceKeys();
        Map<String, String> values = new HashMap<>();
        for (NotificationPreferenceReq pref : prefs) {
            NotificationPreferenceKey key = new NotificationPreferenceKey(pref.channel(), pref.type());
            if (offered.contains(key)) values.put(key.storeKey(), String.valueOf(pref.selected()));
        }
        return values;
    }
}

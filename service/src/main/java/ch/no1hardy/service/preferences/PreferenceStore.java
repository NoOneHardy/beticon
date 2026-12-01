package ch.no1hardy.service.preferences;

import ch.no1hardy.service.preferences.persistence.Preference;
import ch.no1hardy.service.preferences.persistence.PreferenceRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PreferenceStore {
    private final PreferenceRepository repository;

    public Map<String, String> getValues(String userId, Collection<String> keys) {
        return repository.findByIdUserIdAndIdKeyIn(userId, keys).stream()
                .collect(Collectors.toMap(Preference::getKey, Preference::getValue));
    }

    @Transactional
    public void put(String userId, Map<String, String> valuesByKey) {
        repository.saveAll(
                valuesByKey.entrySet().stream()
                        .map(entry -> new Preference(userId, entry.getKey(), entry.getValue()))
                        .toList()
        );
    }

    @Transactional
    public void putMissing(String userId, Map<String, String> valuesByKey) {
        valuesByKey.forEach((key, value) -> repository.insertIfMissing(userId, key, value));
    }
}

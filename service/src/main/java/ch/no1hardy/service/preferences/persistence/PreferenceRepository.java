package ch.no1hardy.service.preferences.persistence;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.ListCrudRepository;

import java.util.Collection;
import java.util.List;

public interface PreferenceRepository extends ListCrudRepository<Preference, PreferenceId> {
    List<Preference> findByIdUserIdAndIdKeyIn(String userId, Collection<String> keys);

    @Modifying
    @NativeQuery("""
            INSERT INTO preference (user_id, preference_key, preference_value) VALUES (:userId, :key, :value)
            ON DUPLICATE KEY UPDATE preference_key = preference_key""")
    void insertIfMissing(String userId, String key, String value);
}

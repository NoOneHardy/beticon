package ch.no1hardy.service.preferences.persistence;

import org.springframework.data.repository.ListCrudRepository;

import java.util.Collection;
import java.util.List;

public interface PreferenceRepository extends ListCrudRepository<Preference, PreferenceId> {
    List<Preference> findByIdUserIdAndIdKeyIn(String userId, Collection<String> keys);
}

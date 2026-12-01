package ch.no1hardy.service.preferences.persistence;

import ch.no1hardy.service.preferences.PreferenceModuleTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionSystemException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreferencePersistenceTest extends PreferenceModuleTestBase {
    @Autowired
    private PreferenceRepository repository;

    @Test
    @DisplayName("save() - should store the user id, the key and the value in their columns")
    void mapsColumns() {
        repository.save(new Preference("me", "theme", "dark"));

        assertThat(jdbcTemplate.queryForMap("select * from preference"))
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of("user_id", "me", "preference_key", "theme", "preference_value", "dark")
                );
    }

    @Test
    @DisplayName("save() - should be rejected by the foreign key for an unknown user")
    void keepsForeignKey() {
        assertThatThrownBy(() -> repository.save(new Preference("unknown", "theme", "dark")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("save() - should reject a missing value")
    void rejectsMissingValue() {
        assertThatThrownBy(() -> repository.save(new Preference("me", "theme", null)))
                .isInstanceOf(TransactionSystemException.class);
    }
}

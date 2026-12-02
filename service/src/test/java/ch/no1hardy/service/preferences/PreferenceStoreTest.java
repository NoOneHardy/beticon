package ch.no1hardy.service.preferences;

import ch.no1hardy.service.preferences.persistence.PreferenceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

class PreferenceStoreTest extends PreferenceModuleTestBase {
    @Autowired
    private PreferenceStore store;

    @MockitoSpyBean
    private PreferenceRepository repository;

    @Test
    @DisplayName("getValues() - should return only the stored values of the user and the keys")
    void returnsValues() {
        insertPreference("me", "theme", "dark");
        insertPreference("me", "language", "de");
        insertPreference("me", "other-key", "x");
        insertPreference("other", "theme", "light");

        assertThat(store.getValues("me", List.of("theme", "language", "unknown")))
                .containsExactlyInAnyOrderEntriesOf(Map.of("theme", "dark", "language", "de"));
        assertThat(store.getValues("me", List.of())).isEmpty();
        assertThat(store.getValues("unknown", List.of("theme"))).isEmpty();
    }

    @Test
    @DisplayName("put() - should add new values, replace stored ones and leave the rest")
    void putsValues() {
        insertPreference("me", "theme", "dark");
        insertPreference("me", "untouched", "x");
        insertPreference("other", "theme", "dark");

        store.put("me", Map.of("theme", "light", "language", "de"));

        assertThat(storedPreferences())
                .containsExactly("me language=de", "me theme=light", "me untouched=x", "other theme=dark");
    }

    @Test
    @DisplayName("put() - should keep any key and value as given")
    void keepsValuesAsGiven() {
        Map<String, String> values = Map.of("a.B-c d", "", "key", " Ünicode=1 ");

        store.put("me", values);

        assertThat(store.getValues("me", values.keySet())).isEqualTo(values);
    }

    @Test
    @DisplayName("put() - should store nothing when one of the values fails")
    void putsAllOrNothing() {
        doAnswer(call -> {
            insertPreference("me", "saved", "x");
            throw new IllegalStateException("failed");
        }).when(repository).saveAll(any());

        assertThatThrownBy(() -> store.put("me", Map.of("theme", "dark")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(storedPreferences()).isEmpty();
    }

    @Test
    @DisplayName("putMissing() - should add missing values and leave the stored ones")
    void putsMissingValues() {
        insertPreference("me", "theme", "dark");
        insertPreference("other", "language", "fr");

        store.putMissing("me", Map.of("theme", "light", "language", "de"));

        assertThat(storedPreferences()).containsExactly("me language=de", "me theme=dark", "other language=fr");
    }

    @Test
    @DisplayName("putMissing() - should store nothing when one of the values fails")
    void putsMissingAllOrNothing() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("theme", "dark");
        values.put("language", null);

        assertThatThrownBy(() -> store.putMissing("me", values))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(storedPreferences()).isEmpty();
    }

    @Test
    @DisplayName("putMissing() - should be rejected by the foreign key for an unknown user")
    void putsMissingOnlyForKnownUsers() {
        assertThatThrownBy(() -> store.putMissing("unknown", Map.of("theme", "dark")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

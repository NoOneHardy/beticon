package ch.no1hardy.service.preferences.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "preference")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Preference {
    @EmbeddedId
    private PreferenceId id;

    @NotNull
    @Column(name = "preference_value")
    private String value;

    public Preference(String userId, String key, String value) {
        this.id = new PreferenceId(userId, key);
        this.value = value;
    }

    public String getKey() {
        return id.key();
    }
}

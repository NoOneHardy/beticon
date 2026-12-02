package ch.no1hardy.service.preferences.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record PreferenceId(String userId, @Column(name = "preference_key") String key) {
}

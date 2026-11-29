package ch.no1hardy.service.storage.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StoragePropertiesTest {
    @Test
    @DisplayName("StorageProperties(String) - should default the location to 'storage'")
    void defaultsLocation() {
        assertThat(new StorageProperties(null).location()).isEqualTo("storage");
    }
}

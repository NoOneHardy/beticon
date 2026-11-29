package ch.no1hardy.service.storage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("storage")
public record StorageProperties(String location) {
    public StorageProperties {
        if (location == null) location = "storage";
    }
}

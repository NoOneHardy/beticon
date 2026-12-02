package ch.no1hardy.service.storage.config;

import ch.no1hardy.service.storage.StorageService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfiguration {
    @Bean
    CommandLineRunner initStorage(StorageService storageService) {
        return args -> storageService.init();
    }
}

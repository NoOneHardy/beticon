package ch.no1hardy.service.storage.config;

import ch.no1hardy.service.storage.service.FileService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@ApplicationModuleTest(verifyAutomatically = false)
class StorageConfigurationTest {
    private static Path location;

    @DynamicPropertySource
    static void useFreshLocation(DynamicPropertyRegistry registry) throws IOException {
        location = Files.createTempDirectory("storage-configuration-test").resolve("storage");
        registry.add("storage.location", location::toString);
    }

    @Test
    @DisplayName("should create the storage directory on startup")
    void createsDirectoryOnStartup() {
        assertThat(location).isDirectory();
    }

    @Test
    @DisplayName("should default the location to 'storage'")
    void defaultsLocation() {
        new ApplicationContextRunner().withUserConfiguration(StorageConfiguration.class)
                .withBean(FileService.class)
                .run(
                        context -> assertThat(context.getBean(StorageProperties.class).location())
                                .isEqualTo("storage")
                );
    }
}

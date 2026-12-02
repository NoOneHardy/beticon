package ch.no1hardy.service.storage.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.FileSystemUtils;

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

    @AfterAll
    static void afterAll() throws IOException {
        FileSystemUtils.deleteRecursively(location.getParent());
    }

    @Test
    @DisplayName("should create the storage directory on startup")
    void createsDirectoryOnStartup() {
        assertThat(location).isDirectory();
    }
}

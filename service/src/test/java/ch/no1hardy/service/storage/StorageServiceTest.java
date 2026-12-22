package ch.no1hardy.service.storage;

import ch.no1hardy.service.storage.domain.StorageException;
import ch.no1hardy.service.storage.config.StorageProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorageServiceTest {
    // Relative like the default location.
    private static final Path ROOT = Path.of("build/storage-service-test");

    private StorageService service;

    @BeforeEach
    void beforeEach() throws IOException {
        FileSystemUtils.deleteRecursively(ROOT);
        service = serviceFor(ROOT.toString());
    }

    @AfterEach
    void afterEach() throws IOException {
        FileSystemUtils.deleteRecursively(ROOT);
    }

    @Test
    @DisplayName("storeAvatar(MultipartFile, String) - should store the file under the user id and return its url")
    void storesAvatar() {
        String url = service.storeAvatar(image("me.png", "avatar"), "user-1");

        assertThat(url).isEqualTo("/cdn/storage-service-test/avatars/user-1.png");
        assertThat(ROOT.resolve("avatars/user-1.png")).hasContent("avatar");
    }

    @Test
    @DisplayName("storeAvatar(MultipartFile, String) - should replace the previous avatar")
    void replacesAvatar() {
        service.storeAvatar(image("me.png", "old"), "user-1");
        service.storeAvatar(image("me.png", "new"), "user-1");

        assertThat(ROOT.resolve("avatars/user-1.png")).hasContent("new");
    }

    @Test
    @DisplayName("storeAvatar(MultipartFile, String) - should keep a name with '../' inside the avatars directory")
    void keepsTraversalInside() {
        service.storeAvatar(image("me.png", "avatar"), "../../user-1.png");

        assertThat(ROOT.resolve("avatars/user-1.png")).hasContent("avatar");
    }

    @Test
    @DisplayName("storeAvatar(MultipartFile, String) - should reject a name that leads into another directory")
    void rejectsOtherDirectory() {
        assertRejected(
                () -> service.storeAvatar(image("me.png", "avatar"), "other/user-1.png"),
                "File upload outside directory."
        );
    }

    @Test
    @DisplayName("storeFlag(MultipartFile) - should store each flag under a new name and return its url")
    void storesFlag() {
        String first = service.storeFlag(image("flag.png", "first"));
        String second = service.storeFlag(image("flag.png", "second"));

        assertThat(first).matches("/cdn/storage-service-test/flags/[0-9a-f-]{36}\\.png").isNotEqualTo(second);
        assertThat(Path.of("build" + first.substring("/cdn".length()))).hasContent("first");
        assertThat(Path.of("build" + second.substring("/cdn".length()))).hasContent("second");
    }

    @Test
    @DisplayName("storeFlag(MultipartFile) - should reject an empty file")
    void rejectsEmptyFile() {
        assertRejected(() -> service.storeFlag(image("flag.png", "")), "File upload empty.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"x.html", "x.svg", "x.xml", "x.HTML", "x.png.html", "x", "x.p-g"})
    @DisplayName("storeAvatar, storeFlag - should reject a file that is not a raster image")
    void rejectsOtherFileTypes(String filename) {
        assertRejected(() -> service.storeAvatar(image(filename, "content"), "user-1"), "File type not allowed.");
        assertRejected(() -> service.storeFlag(image(filename, "content")), "File type not allowed.");
    }

    @Test
    @DisplayName("storeFlag(MultipartFile) - should fail with a server error when the file can't be read")
    void reportsUnreadableFile() {
        MultipartFile unreadable = new MockMultipartFile("file", "flag.png", "image/png", new byte[]{1}) {
            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("unreadable");
            }
        };

        assertThatThrownBy(() -> service.storeFlag(unreadable))
                .isInstanceOf(StorageException.class)
                .hasMessage("File upload failed.")
                .extracting("status")
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("StorageService(StorageProperties) - should reject a blank location")
    void rejectsBlankLocation() {
        assertThatThrownBy(() -> serviceFor("  ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("init() - should create the storage directory")
    void createsDirectory() {
        service.init();

        assertThat(Files.isDirectory(ROOT)).isTrue();
    }

    private void assertRejected(Runnable upload, String message) {
        assertThatThrownBy(upload::run)
                .isInstanceOf(StorageException.class)
                .hasMessage(message)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private StorageService serviceFor(String location) {
        return new StorageService(new StorageProperties(location));
    }

    private MultipartFile image(String filename, String content) {
        return new MockMultipartFile("file", filename, "image/png", content.getBytes());
    }
}

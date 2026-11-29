package ch.no1hardy.service.storage.service;

import ch.no1hardy.service.storage.domain.StorageException;
import ch.no1hardy.service.storage.config.StorageProperties;
import ch.no1hardy.service.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileService implements StorageService, CommandLineRunner {
    private final Logger logger = LoggerFactory.getLogger(FileService.class);
    private final Path root;

    @Autowired
    public FileService(StorageProperties props) {
        if (props.location().trim().isEmpty()) {
            throw new IllegalArgumentException("File upload location can not be empty.");
        }

        this.root = StorageUtils.resolvePath(props.location());
    }

    @Override
    public void run(String... args) {
        Path rootPath = StorageUtils.initDirectory(root);
        logger.info("Init storage directory: {}", rootPath.toAbsolutePath());
    }

    private String store(MultipartFile file, String subDirectory, String name) {
        try {
            if (file.isEmpty() || file.getOriginalFilename() == null) throw new StorageException(
                    "File upload empty.", "Fehler beim Speichern der Datei.", HttpStatus.BAD_REQUEST
            );

            Path subDir = StorageUtils.initDirectory(root, subDirectory);
            String fileName = StorageUtils.renameFile(file, name);
            Path dest = StorageUtils.resolvePath(subDir, fileName);

            if (!dest.getParent().equals(subDir)) throw new StorageException(
                    "File upload outside directory.", "Fehler beim Speichern der Datei.", HttpStatus.BAD_REQUEST
            );

            try (InputStream stream = file.getInputStream()) {
                Files.copy(stream, dest, StandardCopyOption.REPLACE_EXISTING);
                return getUrlPath(dest);
            }

        } catch (IOException e) {
            throw new StorageException("File upload failed.", "Fehler beim Speichern der Datei.");
        }
    }

    @Override
    public String storeAvatar(MultipartFile avatarFile, String userId) {
        return store(avatarFile, "avatars", userId);
    }

    @Override
    public String storeFlag(MultipartFile flagFile) {
        return store(flagFile, "flags", UUID.randomUUID().toString());
    }

    private String getUrlPath(Path path) {
        String url = path.toString().replace("\\", "/");
        return "/cdn" + url.substring(url.indexOf("/"));
    }
}

package ch.no1hardy.service.storage.service;

import ch.no1hardy.service.storage.domain.StorageException;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public abstract class StorageUtils {
    public static Path resolvePath(String path) {
        return trimPath(Paths.get(path));
    }

    public static Path resolvePath(Path parent, String child) {
        return trimPath(parent.resolve(child));
    }

    public static String trimPath(String path) {
        return path.replace("../", "./").replace("..\\", ".\\");
    }

    public static Path trimPath(Path path) {
        return Paths.get(trimPath(path.toString())).normalize();
    }

    public static String renameFile(MultipartFile file, String newName) {
        String newExtension = getFileExtension(newName);
        String extension = getFileExtension(file);

        if (newExtension.equals(extension)) return newName;

        return newExtension.isEmpty() ? newName + "." + extension : newName;
    }

    public static String getFileExtension(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null) return "";
        return getFileExtension(filename);
    }

    public static String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex == -1 || dotIndex == filename.length() - 1) return "";

        String extension = filename.substring(dotIndex + 1).toLowerCase();
        if (!extension.matches("[a-z0-9]+")) return "";

        return extension;
    }

    public static Path initDirectory(Path dir) {
        return initDirectory(dir, "");
    }

    public static Path initDirectory(Path parent, String dir) {
        try {
            Path path = resolvePath(parent, trimPath(dir));
            Files.createDirectories(path);
            return path;
        } catch (Exception e) {
            throw new StorageException(
                    "Could not initialize directory " + dir, "Fehler beim Erstellen des Verzeichnisses."
            );
        }
    }
}

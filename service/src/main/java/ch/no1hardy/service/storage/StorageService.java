package ch.no1hardy.service.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String storeAvatar(MultipartFile avatarFile, String userId);

    String storeFlag(MultipartFile flagFile);
}

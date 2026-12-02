package ch.no1hardy.service.storage.domain;

import ch.no1hardy.service.shared.error.ApiException;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.http.HttpStatus;

@Data
@EqualsAndHashCode(callSuper = false)
public class StorageException extends ApiException {
    private HttpStatus status;

    public StorageException(String message, String displayName) {
        this(message, displayName, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public StorageException(String message, String displayName, HttpStatus status) {
        super(message, displayName);
        this.status = status;
    }
}

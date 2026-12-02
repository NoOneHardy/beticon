package ch.no1hardy.service.user.domain;

import ch.no1hardy.service.shared.error.ApiException;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.http.HttpStatus;

@Data
@EqualsAndHashCode(callSuper = false)
public class UserValidationException extends ApiException {
    private final HttpStatus status = HttpStatus.BAD_REQUEST;

    public UserValidationException(String field) {
        this(
                String.format("User validation failed for field: %s. Please check the input and try again.", field),
                String.format("Das Feld '%s' ist ungültig.", field)
        );
    }

    public UserValidationException(String message, String displayMessage) {
        super(message, displayMessage);
    }
}

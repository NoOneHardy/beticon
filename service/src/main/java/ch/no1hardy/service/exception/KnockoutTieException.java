package ch.no1hardy.service.exception;

import ch.no1hardy.service.shared.error.ApiException;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.http.HttpStatus;

@Data
@EqualsAndHashCode(callSuper = false)
public class KnockoutTieException extends ApiException {
    private final HttpStatus status = HttpStatus.BAD_REQUEST;

    public KnockoutTieException(String message, String displayMessage) {
        super(message, displayMessage);
    }
}

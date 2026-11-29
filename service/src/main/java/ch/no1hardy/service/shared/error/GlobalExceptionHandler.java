package ch.no1hardy.service.shared.error;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(
                        new ApiError(
                                ex.getMessage(), ex.getDisplayMessage(), ex.getStatus().value(), LocalDateTime.now()
                        )
                );
    }

    /**
     * The client sent a body that is not valid JSON or does not fit the request type. A request type Jackson
     * cannot construct at all is a server bug instead and stays on the generic 500 path.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleHttpMessageNotReadableException() {
        return ResponseEntity.status(400)
                .body(new ApiError("Malformed request body", "Ungültige Anfrage", 400, LocalDateTime.now()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenericException(Exception ex) {
        return ResponseEntity.status(500)
                .body(
                        new ApiError(
                                ex.getMessage(), "Ein unerwarteter Fehler ist aufgetreten", 500, LocalDateTime.now()
                        )
                );
    }
}

package ch.no1hardy.service.auth.web;

import ch.no1hardy.service.shared.error.ApiError;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

/**
 * Runs before the catch-all handler in shared, which would otherwise answer these exceptions with a 500.
 */
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthExceptionHandler {
    @ExceptionHandler(SignatureException.class)
    public ResponseEntity<ApiError> handleSignatureException() {
        return ResponseEntity.status(401)
                .body(new ApiError("Invalid token", "Ungültige Authentifikation", 401, LocalDateTime.now()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentialsException() {
        return ResponseEntity.status(401)
                .body(new ApiError("Invalid credentials", "Ungültige Anmeldedaten", 401, LocalDateTime.now()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException() {
        return ResponseEntity.status(403)
                .body(
                        new ApiError(
                                "Not authorized to access this method", "Fehlende Berechtigungen", 403,
                                LocalDateTime.now()
                        )
                );
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiError> handleDisabledException() {
        return ResponseEntity.status(403)
                .body(
                        new ApiError(
                                "This account has been disabled", "Dieser Account ist deaktiviert", 403,
                                LocalDateTime.now()
                        )
                );
    }

    @ExceptionHandler(ExpiredJwtException.class)
    public ResponseEntity<ApiError> handleExpiredJwtException(ExpiredJwtException ex) {
        return ResponseEntity.status(403)
                .body(new ApiError(ex.getMessage(), "Die Session ist abgelaufen", 403, LocalDateTime.now()));
    }
}

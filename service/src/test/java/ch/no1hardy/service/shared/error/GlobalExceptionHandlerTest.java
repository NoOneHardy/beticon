package ch.no1hardy.service.shared.error;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class GlobalExceptionHandlerTest {
    GlobalExceptionHandler handler;

    @BeforeEach
    public void beforeEach() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("should return api exception as api error response")
    public void apiException01() {
        ApiException exception = new TestApiException("Api exception", "display message");

        ResponseEntity<ApiError> response = handler.handleApiException(exception);
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals(500, body.status());
        assertEquals("Api exception", body.message());
        assertEquals("display message", body.displayMessage());
    }

    @Test
    @DisplayName("should return api exception with custom status as api error response")
    public void apiException02() {
        ApiException exception = new TestApiException("Api exception", "display message", HttpStatus.BAD_REQUEST);

        ResponseEntity<ApiError> response = handler.handleApiException(exception);
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals(400, body.status());
        assertEquals("Api exception", body.message());
        assertEquals("display message", body.displayMessage());
    }

    private static class TestApiException extends ApiException {
        TestApiException(String message, String displayMessage) {
            super(message, displayMessage);
        }

        TestApiException(String message, String displayMessage, HttpStatus status) {
            super(status, message, displayMessage);
        }
    }
}

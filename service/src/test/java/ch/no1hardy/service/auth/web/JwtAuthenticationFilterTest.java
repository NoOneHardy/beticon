package ch.no1hardy.service.auth.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.auth.domain.AuthenticatedUser;
import ch.no1hardy.service.exception.user.UserNotFoundException;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JwtAuthenticationFilterTest extends ApiTestBase {
    @Test
    @DisplayName("a valid token logs the user in with their role and renews the cookie")
    void acceptsValidToken() throws Exception {
        logIn("ADMIN", true);

        mockMvc.perform(adminRequest())
                .andExpect(status().isOk())
                .andExpect(cookie().value("jwt", "renewed"));
    }

    @Test
    @DisplayName("a valid token of a user without the admin role is refused on an admin endpoint")
    void refusesMissingRole() throws Exception {
        logIn("USER", true);

        mockMvc.perform(adminRequest())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Not authorized to access this method"));
    }

    @Test
    @DisplayName("a token that is not valid for its user does not log them in")
    void ignoresInvalidToken() throws Exception {
        logIn("ADMIN", false);

        mockMvc.perform(adminRequest())
                .andExpect(status().isForbidden())
                .andExpect(cookie().doesNotExist("jwt"));
    }

    @Test
    @DisplayName("an expired token is rejected and its cookie cleared")
    void rejectsExpiredToken() throws Exception {
        when(jwtService.extractId("token")).thenThrow(new ExpiredJwtException(null, null, "JWT expired"));

        mockMvc.perform(adminRequest())
                .andExpect(status().isForbidden())
                .andExpect(cookie().maxAge("jwt", 0))
                .andExpect(jsonPath("$.message").value("JWT expired"))
                .andExpect(jsonPath("$.displayMessage").value("Die Session ist abgelaufen"))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("a token with a foreign signature is rejected")
    void rejectsForeignSignature() throws Exception {
        when(jwtService.extractId("token")).thenThrow(new SignatureException("JWT signature does not match"));

        mockMvc.perform(adminRequest())
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().doesNotExist("jwt"))
                .andExpect(jsonPath("$.message").value("Invalid token"))
                .andExpect(jsonPath("$.displayMessage").value("Ungültige Authentifikation"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("a token of an unknown user is rejected and its cookie cleared")
    void rejectsUnknownUser() throws Exception {
        when(jwtService.extractId("token")).thenReturn("user-1");
        when(userDetailsService.loadUserByUsername("user-1")).thenThrow(new UserNotFoundException("user-1"));

        mockMvc.perform(adminRequest())
                .andExpect(status().isNotFound())
                .andExpect(cookie().maxAge("jwt", 0))
                .andExpect(jsonPath("$.message").value("User ('user-1') not found."))
                .andExpect(jsonPath("$.displayMessage").value("Benutzer ('user-1') nicht gefunden."))
                .andExpect(jsonPath("$.status").value(404));
    }

    private void logIn(String role, boolean isTokenValid) {
        UserDetails user = new AuthenticatedUser(new Credentials("user-1", "hash", role));

        when(jwtService.extractId("token")).thenReturn("user-1");
        when(userDetailsService.loadUserByUsername("user-1")).thenReturn(user);
        when(jwtService.isTokenValid(eq("token"), any(UserDetails.class))).thenReturn(isTokenValid);
        when(jwtService.generateJwtCookie("user-1")).thenReturn(new Cookie("jwt", "renewed"));
    }

    private static MockHttpServletRequestBuilder adminRequest() {
        return get("/user").cookie(new Cookie("jwt", "token"));
    }
}

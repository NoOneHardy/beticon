package ch.no1hardy.service.auth.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.front.user.UserRes;
import ch.no1hardy.service.model.user.Role;
import ch.no1hardy.service.model.user.UserApplicationStatus;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginControllerTest extends ApiTestBase {
    @Test
    @DisplayName("POST /login - parses the login request")
    void parsesLoginRequest() throws Exception {
        UserRes user = new UserRes("user-1", null, null, null, null, null, null, null, null, null, null, null);
        when(loginService.login(anyString(), anyString())).thenReturn("user-1");
        when(userService.buildLoginResponse("user-1")).thenReturn(user);
        when(jwtService.generateJwtCookie(anyString())).thenReturn(new Cookie("jwt", "token"));

        mockMvc.perform(
                post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "no1hardy", "password": "secret-password"}
                                """)
        )
                .andExpect(status().isOk());

        verify(loginService).login("no1hardy", "secret-password");
    }

    @Test
    @DisplayName("POST /login - answers with the user and sets the jwt cookie")
    void answersWithUserAndCookie() throws Exception {
        UserRes user = new UserRes(
                "user-1", "no1hardy", "hardy@example.com", "Hardy", "Tester", 12, 7, "/cdn/avatar.png", Role.ADMIN,
                LocalDateTime.of(2026, 6, 1, 12, 30, 15), LocalDateTime.of(2026, 5, 31, 8, 15, 45),
                UserApplicationStatus.ACCEPTED
        );
        when(loginService.login("no1hardy", "secret-password")).thenReturn("user-1");
        when(userService.buildLoginResponse("user-1")).thenReturn(user);
        when(jwtService.generateJwtCookie("user-1")).thenReturn(new Cookie("jwt", "token"));

        mockMvc.perform(login())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(cookie().value("jwt", "token"))
                .andExpect(content().json("""
                        {
                          "data": {
                            "id": "user-1",
                            "username": "no1hardy",
                            "email": "hardy@example.com",
                            "firstname": "Hardy",
                            "lastname": "Tester",
                            "points": 12,
                            "lastReviewedPoints": 7,
                            "avatarUrl": "/cdn/avatar.png",
                            "role": "ADMIN",
                            "applicationReviewedAt": "2026-06-01T12:30:15",
                            "emailVerifiedAt": "2026-05-31T08:15:45",
                            "userApplicationStatus": "ACCEPTED"
                          }
                        }
                        """));
    }

    @Test
    @DisplayName("POST /login - rejects wrong credentials without setting a cookie")
    void rejectsWrongCredentials() throws Exception {
        when(loginService.login(any(), any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(login())
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().doesNotExist("jwt"))
                .andExpect(jsonPath("$.message").value("Invalid credentials"))
                .andExpect(jsonPath("$.displayMessage").value("Ungültige Anmeldedaten"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("POST /login - rejects a disabled account")
    void rejectsDisabledAccount() throws Exception {
        when(loginService.login(any(), any())).thenThrow(new DisabledException("disabled"));

        mockMvc.perform(login())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("This account has been disabled"))
                .andExpect(jsonPath("$.displayMessage").value("Dieser Account ist deaktiviert"))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /log-out - clears the jwt cookie")
    void clearsCookie() throws Exception {
        mockMvc.perform(post("/log-out"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true))
                .andExpect(cookie().maxAge("jwt", 0))
                .andExpect(cookie().path("jwt", "/"))
                .andExpect(cookie().httpOnly("jwt", true))
                .andExpect(cookie().secure("jwt", true));
    }

    @Test
    @DisplayName("POST /log-out - rejects the request when nobody is logged in")
    void rejectsLogoutWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/log-out"))
                .andExpect(status().isForbidden())
                .andExpect(cookie().doesNotExist("jwt"))
                .andExpect(jsonPath("$.message").value("Not authorized to access this method"))
                .andExpect(jsonPath("$.displayMessage").value("Fehlende Berechtigungen"))
                .andExpect(jsonPath("$.status").value(403));
    }

    private static MockHttpServletRequestBuilder login() {
        return post("/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "no1hardy", "password": "secret-password"}
                        """);
    }
}

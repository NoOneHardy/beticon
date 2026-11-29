package ch.no1hardy.service.auth.web;

import ch.no1hardy.service.auth.LoginHooks;
import ch.no1hardy.service.auth.service.JwtService;
import ch.no1hardy.service.auth.service.LoginService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LoginController {
    private final LoginService loginService;
    private final LoginHooks loginHooks;
    private final JwtService jwtService;
    private final Logger logger = LoggerFactory.getLogger(LoginController.class);

    @PostMapping("/login")
    public Object login(@RequestBody LoginReq dto, HttpServletResponse response) {
        logger.info("POST /login");
        String userId = loginService.login(dto.username(), dto.password());
        Object body = loginHooks.buildLoginResponse(userId);

        response.addCookie(jwtService.generateJwtCookie(userId));
        return body;
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/log-out")
    public Boolean logout(HttpServletResponse response) {
        logger.info("POST /log-out");
        Cookie cookie = new Cookie("jwt", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);

        response.addCookie(cookie);
        return true;
    }
}

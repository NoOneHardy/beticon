package ch.no1hardy.service.user;

import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.auth.SecurityHelper;
import ch.no1hardy.service.notification.MailService;
import ch.no1hardy.service.notification.NotificationService;
import ch.no1hardy.service.storage.StorageService;
import ch.no1hardy.service.verification.VerificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
@Import(UserModuleTestBase.PasswordEncoderConfiguration.class)
public abstract class UserModuleTestBase {
    @TestConfiguration
    static class PasswordEncoderConfiguration {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }

    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected AuthService authService;
    @MockitoBean
    protected VerificationService verificationService;
    @MockitoBean
    protected NotificationService notificationService;
    @MockitoBean
    protected StorageService storageService;
    @MockitoBean
    protected UserPointsLookup pointsLookup;
    @MockitoBean
    protected MailService mailService;

    @BeforeEach
    void insertUsers() {
        insertUser("me-me");
        insertUser("other");
        SecurityHelper.mockUserLogin(authService, "me-me");
    }

    @BeforeEach
    void lookUpPoints() {
        when(pointsLookup.getPointsByUserId(any())).thenAnswer(
                call -> call.<Collection<String>>getArgument(0).stream()
                        .collect(Collectors.toMap(Function.identity(), id -> new UserPoints(12, 7)))
        );
    }

    @AfterEach
    void deleteEverything() {
        jdbcTemplate.update("delete from `beticon-user`");
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status)" +
                        " values (?, now(), now(), ?, 'First', 'Last', ?, ?, 0, 0)",
                id, id + "@example.com", passwordEncoder.encode("password of " + id), id
        );
    }

    protected Map<String, Object> user(String id) {
        return jdbcTemplate.queryForMap("select * from `beticon-user` where id = ?", id);
    }

    protected void set(String id, String assignment) {
        jdbcTemplate.update("update `beticon-user` set " + assignment + " where id = ?", id);
    }

    protected int countUsers() {
        return jdbcTemplate.queryForObject("select count(*) from `beticon-user`", Integer.class);
    }
}

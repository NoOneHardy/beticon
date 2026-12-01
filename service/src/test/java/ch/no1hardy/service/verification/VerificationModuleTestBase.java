package ch.no1hardy.service.verification;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationModuleTest(verifyAutomatically = false)
public abstract class VerificationModuleTestBase {
    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertUsers() {
        List.of("me", "other").forEach(this::insertUser);
    }

    @AfterEach
    void deleteEverything() {
        List.of("verification_code", "`beticon-user`")
                .forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUser(String id) {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role) values (?, now(), now(), ?, 'A', 'B', 'pw', ?, 0)",
                id, id + "@example.com", id
        );
    }

    protected void insertCode(
            String code, String user, VerificationCodeType type, int expiresInMinutes, int createdMinutesAgo
    ) {
        LocalDateTime now = LocalDateTime.now();
        insertCode(code, user, type, now.plusMinutes(expiresInMinutes), now.minusMinutes(createdMinutesAgo));
    }

    protected void insertCode(
            String code, String user, VerificationCodeType type, LocalDateTime expiresAt, LocalDateTime createdAt
    ) {
        jdbcTemplate.update(
                "insert into verification_code (id, created_at, updated_at, code, expires_at, type, user_id)" +
                        " values (?, ?, ?, ?, ?, ?, ?)",
                "id-" + code, createdAt, createdAt, code, expiresAt, type == null ? null : type.ordinal(), user
        );
    }

    protected List<String> storedCodes() {
        return jdbcTemplate.queryForList("select code from verification_code order by code", String.class);
    }
}

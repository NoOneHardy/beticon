package ch.no1hardy.service;

import ch.no1hardy.service.auth.service.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GlobalDataFlowTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 6, 11, 18, 0);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void insertUser() {
        jdbcTemplate.update(
                "insert into `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password," +
                        " username, role, user_application_status)" +
                        " values ('me', now(), now(), 'me@example.com', 'A', 'B', 'pw', 'me', 0, 0)"
        );
    }

    @AfterEach
    void deleteEverything() {
        List.of("notification", "`beticon-user`").forEach(table -> jdbcTemplate.update("delete from " + table));
    }

    private void insertUnread(String id, LocalDateTime createdAt) {
        jdbcTemplate.update(
                "insert into notification (id, created_at, updated_at, title, content, route, type, is_read, user_id)" +
                        " values (?, ?, ?, 'Title', 'Content', '/route', 'NEW_GAME', false, 'me')",
                id, createdAt, createdAt
        );
    }

    @Test
    @DisplayName("DELETE /notification/{id} - should answer with the notifications that are left unread")
    void showsNotificationsAfterTheWrite() throws Exception {
        insertUnread("n1", BASE);
        insertUnread("n2", BASE.plusHours(1));

        mockMvc.perform(delete("/notification/n2").cookie(jwtService.generateJwtCookie("me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true))
                .andExpect(jsonPath("$.globalData.notifications.length()").value(1))
                .andExpect(jsonPath("$.globalData.notifications[0].id").value("n1"));
    }
}

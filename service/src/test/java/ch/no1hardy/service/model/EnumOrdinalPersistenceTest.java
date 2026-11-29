package ch.no1hardy.service.model;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Enums are stored as ordinals, so each insert uses the first ordinal past the range an older Hibernate
 * pinned with a CHECK constraint. Adding an enum constant must not need a schema change.
 */
@SpringBootTest
@Transactional
public class EnumOrdinalPersistenceTest {
    @PersistenceContext
    private EntityManager entityManager;

    static Stream<Arguments> ordinalsBeyondStaleRange() {
        return Stream.of(
                Arguments.of(
                        "beticon-user.role = 2",
                        """
                                INSERT INTO `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, points, username, role)
                                VALUES ('u1', NOW(), NOW(), 'a@b.c', 'A', 'B', 'pw', 0, 'ab', 2)"""
                ),
                Arguments.of(
                        "beticon-user.user_application_status = 3",
                        """
                                INSERT INTO `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, points, username, role, user_application_status)
                                VALUES ('u1', NOW(), NOW(), 'a@b.c', 'A', 'B', 'pw', 0, 'ab', 0, 3)"""
                ),
                Arguments.of("notification_preference.channel = 2", """
                        INSERT INTO notification_preference (id, created_at, updated_at, selected, channel)
                        VALUES ('n1', NOW(), NOW(), TRUE, 2)"""),
                Arguments.of("notification_preference.type = 6", """
                        INSERT INTO notification_preference (id, created_at, updated_at, selected, type)
                        VALUES ('n1', NOW(), NOW(), TRUE, 6)"""),
                Arguments.of("verification_code.type = 2", """
                        INSERT INTO verification_code (id, created_at, updated_at, type)
                        VALUES ('v1', NOW(), NOW(), 2)""")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ordinalsBeyondStaleRange")
    void shouldAcceptOrdinalBeyondTheStaleCheckRange(String column, String insert) {
        assertEquals(1, entityManager.createNativeQuery(insert).executeUpdate());
    }
}

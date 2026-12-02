package ch.no1hardy.service.user.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ch.no1hardy.service.user.UserModuleTestBase;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Enums are stored as ordinals, so each insert uses the first ordinal past the range an older Hibernate
 * pinned with a CHECK constraint. Adding an enum constant must not need a schema change.
 */
@Transactional
class EnumOrdinalPersistenceTest extends UserModuleTestBase {
    @PersistenceContext
    private EntityManager entityManager;

    static Stream<Arguments> ordinalsBeyondStaleRange() {
        return Stream.of(
                Arguments.of(
                        "beticon-user.role = 2",
                        """
                                INSERT INTO `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, username, role)
                                VALUES ('u1', NOW(), NOW(), 'a@b.c', 'A', 'B', 'pw', 'ab', 2)"""
                ),
                Arguments.of(
                        "beticon-user.user_application_status = 3",
                        """
                                INSERT INTO `beticon-user` (id, created_at, updated_at, email, firstname, lastname, password, username, role, user_application_status)
                                VALUES ('u1', NOW(), NOW(), 'a@b.c', 'A', 'B', 'pw', 'ab', 0, 3)"""
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ordinalsBeyondStaleRange")
    void shouldAcceptOrdinalBeyondTheStaleCheckRange(String column, String insert) {
        assertEquals(1, entityManager.createNativeQuery(insert).executeUpdate());
    }
}

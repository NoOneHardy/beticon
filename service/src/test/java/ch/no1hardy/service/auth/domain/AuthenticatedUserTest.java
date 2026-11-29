package ch.no1hardy.service.auth.domain;

import ch.no1hardy.service.auth.Credentials;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticatedUserTest {
    private final AuthenticatedUser user = new AuthenticatedUser(new Credentials("user-1", "hash", "ADMIN"));

    @Test
    @DisplayName("should be identified by the user id, not the changeable username")
    void isIdentifiedById() {
        assertThat(user.getUsername()).isEqualTo("user-1");
    }

    @Test
    @DisplayName("should carry the password hash")
    void carriesPasswordHash() {
        assertThat(user.getPassword()).isEqualTo("hash");
    }

    @Test
    @DisplayName("should have the role as its only authority")
    void hasRoleAsAuthority() {
        assertThat(user.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }
}

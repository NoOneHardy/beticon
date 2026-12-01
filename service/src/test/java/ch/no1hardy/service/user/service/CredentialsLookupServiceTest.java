package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.CredentialsLookup;
import ch.no1hardy.service.user.UserModuleTestBase;

import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CredentialsLookupServiceTest extends UserModuleTestBase {
    @Autowired
    private CredentialsLookup credentialsLookup;

    @Test
    @DisplayName("credentials - should be found by id for deleted users too, and by username for active ones")
    void findsCredentials() {
        set("other", "role = 1, password = 'hash'");
        assertThat(credentialsLookup.findCredentialsByUsername("other"))
                .contains(new Credentials("other", "hash", "ADMIN"));

        set("other", "deleted_at = now()");
        assertThat(credentialsLookup.getCredentials("other")).isEqualTo(new Credentials("other", "hash", "ADMIN"));
        assertThat(credentialsLookup.findCredentialsByUsername("other")).isEmpty();
        assertThatThrownBy(() -> credentialsLookup.getCredentials("unknown")).isInstanceOf(UserNotFoundException.class);
    }
}

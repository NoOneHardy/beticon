package ch.no1hardy.service.auth;

import ch.no1hardy.service.shared.error.ApiException;

import java.util.Optional;

public interface CredentialsLookup {
    /**
     * @throws ApiException the owning module's not-found error, if there is no such user
     */
    Credentials getCredentials(String userId) throws ApiException;

    Optional<Credentials> findCredentialsByUsername(String username);
}

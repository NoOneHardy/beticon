package ch.no1hardy.service.auth;

import ch.no1hardy.service.shared.error.ApiException;

import java.util.Optional;

public interface CredentialsLookup {
    Credentials getCredentials(String userId) throws ApiException;

    Optional<Credentials> findCredentialsByUsername(String username);
}

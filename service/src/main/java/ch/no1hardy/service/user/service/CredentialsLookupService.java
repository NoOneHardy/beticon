package ch.no1hardy.service.user.service;

import ch.no1hardy.service.auth.Credentials;
import ch.no1hardy.service.auth.CredentialsLookup;
import ch.no1hardy.service.user.domain.UserNotFoundException;
import ch.no1hardy.service.user.persistence.User;
import ch.no1hardy.service.user.persistence.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
class CredentialsLookupService implements CredentialsLookup {
    private final UserRepository repository;

    @Override
    public Credentials getCredentials(String userId) {
        return repository.findById(userId).map(this::toCredentials)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public Optional<Credentials> findCredentialsByUsername(String username) {
        return repository.findByUsername(username).map(this::toCredentials);
    }

    private Credentials toCredentials(User user) {
        return new Credentials(user.getId(), user.getPassword(), user.getRole().name());
    }
}

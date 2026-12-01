package ch.no1hardy.service.verification;

import ch.no1hardy.service.verification.persistence.VerificationCode;
import ch.no1hardy.service.verification.persistence.VerificationCodeRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;

@Service
@AllArgsConstructor
public class VerificationService {
    private final VerificationCodeRepository repository;

    @Transactional
    public String issue(String userId, VerificationCodeType type, int validMinutes) {
        return repository.save(new VerificationCode(userId, type, validMinutes)).getCode();
    }

    public Optional<String> check(String code, VerificationCodeType type) {
        Optional<String> userId = repository.findByCode(code).map(VerificationCode::getUserId);
        if (userId.isPresent() && !isMostRecent(code, userId.get(), type)) {
            throw new VerificationException("Invalid verification code", "Ungültiger Verifizierungscode");
        }
        return userId;
    }

    @Transactional
    public void delete(String code) {
        repository.findByCode(code).ifPresent(repository::delete);
    }

    @Transactional
    public void clearExpired() {
        repository.findAll().stream()
                .filter(VerificationCode::isExpired)
                .forEach(repository::delete);
    }

    private boolean isMostRecent(String code, String userId, VerificationCodeType type) {
        return findMostRecent(userId, type)
                .filter(mostRecent -> mostRecent.getCode().equals(code))
                .isPresent();
    }

    private Optional<VerificationCode> findMostRecent(String userId, VerificationCodeType type) {
        return repository.findByUserId(userId).stream()
                .filter(code -> code.getType() == type)
                .filter(Predicate.not(VerificationCode::isExpired))
                .max(Comparator.comparing(VerificationCode::getCreatedAt));
    }
}

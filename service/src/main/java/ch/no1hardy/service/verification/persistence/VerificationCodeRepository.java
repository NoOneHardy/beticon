package ch.no1hardy.service.verification.persistence;

import org.springframework.data.repository.ListCrudRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationCodeRepository extends ListCrudRepository<VerificationCode, String> {
    Optional<VerificationCode> findByCode(String code);

    List<VerificationCode> findByUserId(String userId);
}

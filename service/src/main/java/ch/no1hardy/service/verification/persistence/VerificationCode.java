package ch.no1hardy.service.verification.persistence;

import ch.no1hardy.service.shared.persistence.BaseEntity;
import ch.no1hardy.service.verification.VerificationCodeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = "verification_code")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerificationCode extends BaseEntity {
    private String code;
    private LocalDateTime expiresAt;
    private VerificationCodeType type;
    private String userId;

    public VerificationCode(String userId, VerificationCodeType type, int validMinutes) {
        this.code = UUID.randomUUID().toString();
        this.expiresAt = LocalDateTime.now().plusMinutes(validMinutes);
        this.type = type;
        this.userId = userId;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }
}

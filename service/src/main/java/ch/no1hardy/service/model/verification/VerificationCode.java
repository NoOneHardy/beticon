package ch.no1hardy.service.model.verification;

import ch.no1hardy.service.shared.persistence.BaseEntity;
import ch.no1hardy.service.model.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Entity
@Table(name = "verification_code")
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
public class VerificationCode extends BaseEntity {
    private final String code = this.generateCode();
    private LocalDateTime expiresAt;
    private VerificationCodeType type;

    @ManyToOne
    private User user;

    public VerificationCode(VerificationCodeType type, User user) {
        this(10, type, user);
    }

    public VerificationCode(int validMinutes, VerificationCodeType type, User user) {
        this(LocalDateTime.now().plusMinutes(validMinutes), type, user);
    }

    public VerificationCode(LocalDateTime expiresAt, VerificationCodeType type, User user) {
        super();
        this.expiresAt = expiresAt;
        this.type = type;
        this.user = user;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(this.expiresAt);
    }

    public boolean isValid() {
        return !isExpired();
    }

    private String generateCode() {
        return UUID.randomUUID().toString();
    }
}

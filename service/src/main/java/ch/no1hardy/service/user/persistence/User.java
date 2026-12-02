package ch.no1hardy.service.user.persistence;

import ch.no1hardy.service.user.domain.UserApplicationStatus;
import ch.no1hardy.service.user.domain.Role;
import ch.no1hardy.service.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "beticon-user")
@EqualsAndHashCode(callSuper = false)
public class User extends BaseEntity {
    @NotNull
    private String username;

    @NotNull
    private String password;

    @NotNull
    private String email;

    @NotNull
    private String firstname;

    @NotNull
    private String lastname;

    @NotNull
    private Role role = Role.USER;

    private String avatarUrl;

    private LocalDateTime emailVerifiedAt;

    private LocalDateTime applicationReviewedAt;
    private UserApplicationStatus userApplicationStatus = UserApplicationStatus.PENDING;

    public boolean isConfirmed() {
        return isActive() && isApproved() && isEmailConfirmed();
    }

    public boolean isApproved() {
        return getApplicationReviewedAt() != null && getUserApplicationStatus() == UserApplicationStatus.ACCEPTED;
    }

    public boolean isEmailConfirmed() {
        return getEmailVerifiedAt() != null;
    }

    public boolean isDenied() {
        return getApplicationReviewedAt() != null && getUserApplicationStatus() == UserApplicationStatus.DENIED;
    }

    public void approve() {
        if (getUserApplicationStatus() == UserApplicationStatus.ACCEPTED) return;

        this.setApplicationReviewedAt(LocalDateTime.now());
        this.setUserApplicationStatus(UserApplicationStatus.ACCEPTED);
    }

    public void deny() {
        if (getUserApplicationStatus() == UserApplicationStatus.DENIED) return;

        this.setApplicationReviewedAt(LocalDateTime.now());
        this.setUserApplicationStatus(UserApplicationStatus.DENIED);
    }
}

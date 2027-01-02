package ch.no1hardy.service.game.persistence;

import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.shared.persistence.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.Duration;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "score")
@EqualsAndHashCode(callSuper = false)
public class Score extends BaseEntity {
    private static final Duration CORRECTION_WINDOW = Duration.ofMinutes(5);

    @NotNull
    @OneToOne
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    private Game game;

    @NotNull
    @Valid
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "home", column = @Column(name = "score_team_home")),
            @AttributeOverride(name = "guest", column = @Column(name = "score_team_guest"))
    })
    private Scoreline scoreline;

    public boolean isCorrectableAt(LocalDateTime time) {
        return !time.isAfter(getCreatedAt().plus(CORRECTION_WINDOW));
    }

    public boolean isModified() {
        return !isCorrectableAt(getUpdatedAt());
    }

    public Integer getScoreTeamHome() {
        return scoreline == null ? null : scoreline.home();
    }

    public Integer getScoreTeamGuest() {
        return scoreline == null ? null : scoreline.guest();
    }

}

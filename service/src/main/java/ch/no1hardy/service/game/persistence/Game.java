package ch.no1hardy.service.game.persistence;

import ch.no1hardy.service.game.GameInfo;
import ch.no1hardy.service.shared.persistence.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Data
@Entity
@Table(name = "game")
@EqualsAndHashCode(callSuper = true)
public class Game extends BaseEntity {
    @NotNull
    private LocalDateTime timestamp;

    @ManyToOne
    @NotNull
    @ToString.Exclude
    private Group group;

    @NotNull
    private String teamHomeId;

    @NotNull
    private String teamGuestId;

    @OneToOne
    private Score result;

    public Stream<String> teamIds() {
        return Stream.of(teamHomeId, teamGuestId).filter(Objects::nonNull);
    }

    public Boolean isInFuture() {
        return LocalDateTime.now().isBefore(this.getTimestamp());
    }

    public boolean hasKickedOff(LocalDateTime now) {
        return !timestamp.isAfter(now);
    }

    public boolean isOpenForBetting(LocalDateTime now) {
        return !hasResult() && !hasKickedOff(now);
    }

    public Boolean isKnockout() {
        if (getGroup() == null) return false;
        return getGroup().getIsKnockout();
    }

    public Boolean hasResult() {
        return getResult() != null && getResult().isActive();
    }

    public Boolean isGroupPhase() {
        if (getGroup() == null) return true;
        return !isKnockout();
    }

    public GameInfo toInfo() {
        return new GameInfo(
                getId(), group.getId(), timestamp, isKnockout(), teamHomeId, teamGuestId,
                Optional.ofNullable(result).map(Score::getScoreline)
        );
    }
}

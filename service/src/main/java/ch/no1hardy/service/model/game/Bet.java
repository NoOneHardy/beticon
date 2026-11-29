package ch.no1hardy.service.model.game;

import ch.no1hardy.service.game.PlacedBet;
import ch.no1hardy.service.game.Scoreline;
import ch.no1hardy.service.front.game.BetReq;
import ch.no1hardy.service.shared.persistence.BaseEntity;
import ch.no1hardy.service.model.user.User;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Objects;

@Data
@Entity
@Table(name = "bet")
public class Bet extends BaseEntity {
    @NotNull
    private Integer joker;

    @NotNull
    @ManyToOne
    private User user;

    @NotNull
    private String gameId;

    @Valid
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "home", column = @Column(name = "score_team_home")),
            @AttributeOverride(name = "guest", column = @Column(name = "score_team_guest"))
    })
    private Scoreline scoreline;

    /**
     * The stored Points of this Bet. Null while the Game has no Result.
     */
    private Integer points;

    public Integer getScoreTeamHome() {
        return scoreline == null ? null : scoreline.home();
    }

    public Integer getScoreTeamGuest() {
        return scoreline == null ? null : scoreline.guest();
    }

    public boolean equals(BetReq bet) {
        return Objects.equals(this.getScoreTeamGuest(), bet.scoreTeamGuest())
                && Objects.equals(this.getScoreTeamHome(), bet.scoreTeamHome())
                && Objects.equals(this.getJoker(), bet.joker());
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    public PointsBreakdown score(Scoreline result) {
        return Scoring.score(scoreline, result, joker);
    }

    public PlacedBet toPlacedBet() {
        return new PlacedBet(getId(), gameId, getScoreTeamHome(), getScoreTeamGuest(), joker, getUpdatedAt());
    }
}

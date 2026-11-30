package ch.no1hardy.service.scoring.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "bet_points")
public class BetPointsEntry {
    @Id
    private String betId;

    @NotNull
    private String userId;

    @Setter
    private Integer points;

    public BetPointsEntry(String betId, String userId) {
        this.betId = betId;
        this.userId = userId;
    }
}

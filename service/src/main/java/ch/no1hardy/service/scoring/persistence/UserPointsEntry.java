package ch.no1hardy.service.scoring.persistence;

import ch.no1hardy.service.scoring.PointsTotal;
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
@Table(name = "user_points")
public class UserPointsEntry {
    @Id
    private String userId;

    @Setter
    @NotNull
    private Integer total = 0;

    private Integer lastReviewed = 0;

    public UserPointsEntry(String userId) {
        this.userId = userId;
    }

    public void snapshotTotal() {
        lastReviewed = total;
    }

    public PointsTotal toPointsTotal() {
        return new PointsTotal(total, lastReviewed);
    }
}

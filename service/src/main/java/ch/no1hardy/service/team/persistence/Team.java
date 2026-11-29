package ch.no1hardy.service.team.persistence;

import ch.no1hardy.service.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@Entity
@Table(name = "team")
@EqualsAndHashCode(callSuper = true)
public class Team extends BaseEntity {
    @NotNull
    private String name;

    @NotNull
    private String shortName;

    @NotNull
    private String flag;
}

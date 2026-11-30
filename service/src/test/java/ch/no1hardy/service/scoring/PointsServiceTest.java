package ch.no1hardy.service.scoring;

import ch.no1hardy.service.service.UserPoints;
import ch.no1hardy.service.service.UserPointsLookup;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PointsServiceTest extends ScoringModuleTestBase {
    @Autowired
    private PointsService service;
    @Autowired
    private UserPointsLookup userPointsLookup;

    @Test
    @DisplayName("getTotalsByUserId() - should give 0 to users without stored points and leave other users out")
    void givesTotals() {
        storeTotal("me", 12, 7);
        storeTotal("other", 3, null);

        assertThat(service.getTotalsByUserId(List.of("me", "idle")))
                .isEqualTo(Map.of("me", new PointsTotal(12, 7), "idle", new PointsTotal(0, 0)));
    }

    @Test
    @DisplayName("getPointsByUserId() - should tell the user module the totals, a missing review included")
    void tellsUserModule() {
        storeTotal("me", 12, 7);
        storeTotal("other", 3, null);

        assertThat(userPointsLookup.getPointsByUserId(List.of("me", "other", "idle"))).isEqualTo(
                Map.of("me", new UserPoints(12, 7), "other", new UserPoints(3, null), "idle", new UserPoints(0, 0))
        );
    }
}

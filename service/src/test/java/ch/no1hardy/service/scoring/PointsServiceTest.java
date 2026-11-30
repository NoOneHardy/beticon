package ch.no1hardy.service.scoring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PointsServiceTest extends ScoringModuleTestBase {
    @Autowired
    private PointsService service;

    @Test
    @DisplayName("getTotalsByUserId() - should give 0 to users without stored points and leave other users out")
    void givesTotals() {
        storeTotal("me", 12, 7);
        storeTotal("other", 3, null);

        assertThat(service.getTotalsByUserId(List.of("me", "idle")))
                .isEqualTo(Map.of("me", new PointsTotal(12, 7), "idle", new PointsTotal(0, 0)));
    }
}

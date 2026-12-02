package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.service.UserPoints;
import ch.no1hardy.service.service.UserPointsLookup;
import ch.no1hardy.service.scoring.ScoringModuleTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class UserPointsLookupServiceTest extends ScoringModuleTestBase {
    @Autowired
    private UserPointsLookup userPointsLookup;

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

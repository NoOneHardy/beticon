package ch.no1hardy.service.game.mapping;

import ch.no1hardy.service.game.service.GameResponseContext;
import ch.no1hardy.service.game.service.TeamResponseContext;
import ch.no1hardy.service.game.GameModuleTestBase;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.game.persistence.Group;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class GroupMapperTest extends GameModuleTestBase {
    @Autowired
    private GroupMapper groupMapper;

    @Test
    @DisplayName("toDto(Group) - should map the joker quota")
    void toDto01() {
        JokerQuota quota = new JokerQuota(9, 5, 10, 6);
        GameResponseContext data = new GameResponseContext(
                new TeamResponseContext(Map.of(), List.of()), Map.of(), Map.of()
        );

        assertThat(groupMapper.toDto(new Group(), quota, data).jokerQuota()).isEqualTo(quota);
    }
}

package ch.no1hardy.service.service;

import ch.no1hardy.service.shared.error.MissingRequestBodyException;
import ch.no1hardy.service.shared.error.MissingRequestPropertyException;
import ch.no1hardy.service.front.team.TeamReq;
import ch.no1hardy.service.front.team.TeamRes;
import ch.no1hardy.service.model.team.Team;
import ch.no1hardy.service.model.team.TeamRepository;
import ch.no1hardy.service.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
public class TeamServiceTest {
    @MockitoBean
    private TeamRepository repository;
    @MockitoBean
    private StorageService storageService;

    @Autowired
    private TeamService teamService;

    @BeforeEach
    void beforeEach() {
        Team mockTeam = new Team();
        mockTeam.setFlag("flag-1");
        mockTeam.setName("Team 1");
        mockTeam.setId("team-1");
        mockTeam.setShortName("T1");
        mockTeam.setGamesHome(List.of());
        mockTeam.setGamesGuest(List.of());

        when(repository.save(any(Team.class))).thenReturn(mockTeam);
    }

    @Test
    void shouldCreateAndMapTeamFromDto() {
        TeamReq req = new TeamReq(
                "Team 1",
                "flag-1",
                "T1"
        );

        TeamRes res = teamService.create(req);
        assertEquals("flag-1", res.flag());
        assertEquals("Team 1", res.name());
        assertEquals("T1", res.shortName());
        assertEquals("team-1", res.id());
    }

    @Test
    void shouldListActiveTeamsSortedByName() {
        Team activeB = new Team();
        activeB.setId("team-2");
        activeB.setName("Zulu");
        activeB.setShortName("ZU");
        activeB.setFlag("flag-2");

        Team activeA = new Team();
        activeA.setId("team-1");
        activeA.setName("Alpha");
        activeA.setShortName("AL");
        activeA.setFlag("flag-1");

        Team deleted = new Team();
        deleted.setId("team-3");
        deleted.setName("Bravo");
        deleted.setShortName("BR");
        deleted.setFlag("flag-3");
        deleted.delete();

        when(repository.findAll()).thenReturn(List.of(activeB, activeA, deleted));

        List<TeamRes> teams = teamService.list();
        assertEquals(2, teams.size());
        assertEquals("Alpha", teams.getFirst().name());
        assertEquals("Zulu", teams.get(1).name());
    }

    @Test
    void shouldThrowErrorIfDtoIsNull() {
        MissingRequestBodyException e = assertThrows(MissingRequestBodyException.class, () -> {
            // Call create method with null
            teamService.create(null);
        });
        assertEquals("Missing request body", e.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void shouldThrowErrorIfPropertyIsMissing() {
        TeamReq req = new TeamReq(null, null, null);

        MissingRequestPropertyException eName = assertThrows(MissingRequestPropertyException.class, () -> {
            // Call create method with empty dto
            teamService.create(req);
        });
        assertEquals("Request body is missing property 'name' of type 'string'", eName.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, eName.getStatus());

        // Set name so flag is the only null value
        TeamReq namedReq = new TeamReq("Team 1", null, null);

        MissingRequestPropertyException eFlag = assertThrows(MissingRequestPropertyException.class, () -> {
            teamService.create(namedReq);
        });
        assertEquals("Request body is missing property 'flag' of type 'string'", eFlag.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, eFlag.getStatus());
    }

    @Test
    @DisplayName("getTeamsById(Collection<String>) - should map the known ids to their teams, deleted ones included")
    void getsTeamsById() {
        Team active = new Team();
        active.setId("team-1");
        active.setName("Alpha");
        Team deleted = new Team();
        deleted.setId("team-2");
        deleted.setName("Bravo");
        deleted.delete();
        List<String> ids = List.of("team-1", "team-2", "unknown");
        when(repository.findAllById(ids)).thenReturn(List.of(active, deleted));

        assertEquals(
                Map.of(
                        "team-1", new TeamRes("team-1", "Alpha", null, null),
                        "team-2", new TeamRes("team-2", "Bravo", null, null)
                ),
                teamService.getTeamsById(ids)
        );
    }
}

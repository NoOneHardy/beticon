package ch.no1hardy.service.team;

import ch.no1hardy.service.shared.error.MissingRequestBodyException;
import ch.no1hardy.service.shared.error.MissingRequestPropertyException;
import ch.no1hardy.service.storage.StorageService;
import ch.no1hardy.service.team.mapping.TeamMapper;
import ch.no1hardy.service.team.persistence.Team;
import ch.no1hardy.service.team.persistence.TeamRepository;
import ch.no1hardy.service.team.web.TeamReq;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(verifyAutomatically = false)
class TeamServiceTest {
    @MockitoBean
    private StorageService storageService;

    @MockitoSpyBean
    private TeamMapper mapper;

    @Autowired
    private TeamRepository repository;

    @Autowired
    private TeamService teamService;

    @AfterEach
    void afterEach() {
        repository.deleteAll();
    }

    private Team store(String name, String shortName, String flag, boolean deleted) {
        Team team = new Team();
        team.setName(name);
        team.setShortName(shortName);
        team.setFlag(flag);
        if (deleted) team.delete();
        return repository.save(team);
    }

    @Test
    @DisplayName("create(TeamReq) - should store the team and answer with it")
    void createsTeam() {
        TeamRes res = teamService.create(new TeamReq("Team 1", "flag-1", "T1"));

        Team stored = repository.findById(res.id()).orElseThrow();
        assertEquals(new TeamRes(stored.getId(), "Team 1", "T1", "flag-1"), res);
        assertEquals("Team 1", stored.getName());
        assertEquals("T1", stored.getShortName());
        assertEquals("flag-1", stored.getFlag());
    }

    @Test
    @DisplayName("create(TeamReq) - should store nothing when a later step fails")
    void storesNothingOnFailure() {
        doThrow(new IllegalStateException("mapping failed")).when(mapper).toDto(any(Team.class));

        assertThrows(IllegalStateException.class, () -> teamService.create(new TeamReq("Team 1", "flag-1", "T1")));

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("list() - should list the active teams sorted by name")
    void listsActiveTeamsSortedByName() {
        store("Zulu", "ZU", "flag-2", false);
        store("Alpha", "AL", "flag-1", false);
        store("Bravo", "BR", "flag-3", true);

        assertThat(teamService.list()).extracting(TeamRes::name).containsExactly("Alpha", "Zulu");
    }

    @Test
    @DisplayName("getTeamsById(Collection<String>) - should map the known ids to their teams, deleted ones included")
    void getsTeamsById() {
        String active = store("Alpha", "AL", "flag-1", false).getId();
        String deleted = store("Bravo", "BR", "flag-2", true).getId();
        store("Zulu", "ZU", "flag-3", false);

        assertEquals(
                Map.of(
                        active, new TeamRes(active, "Alpha", "AL", "flag-1"),
                        deleted, new TeamRes(deleted, "Bravo", "BR", "flag-2")
                ),
                teamService.getTeamsById(List.of(active, deleted, "unknown"))
        );
    }

    @Test
    @DisplayName("uploadFlag(MultipartFile) - should answer with the URL of the stored flag")
    void uploadsFlag() {
        MockMultipartFile flag = new MockMultipartFile("file", "sui.png", "image/png", new byte[]{1, 2, 3});
        when(storageService.storeFlag(flag)).thenReturn("/cdn/flags/sui.png");

        assertEquals("/cdn/flags/sui.png", teamService.uploadFlag(flag));
    }

    @Test
    @DisplayName("create(TeamReq) - should reject a missing request")
    void rejectsMissingRequest() {
        MissingRequestBodyException e = assertThrows(
                MissingRequestBodyException.class, () -> teamService.create(null)
        );
        assertEquals("Missing request body", e.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"name,,,", "flag,Team 1,,", "shortName,Team 1,flag-1,"})
    @DisplayName("create(TeamReq) - should name the first missing property")
    void rejectsMissingProperty(String missing, String name, String flag, String shortName) {
        MissingRequestPropertyException e = assertThrows(
                MissingRequestPropertyException.class, () -> teamService.create(new TeamReq(name, flag, shortName))
        );
        assertEquals("Request body is missing property '" + missing + "' of type 'string'", e.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }
}

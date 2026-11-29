package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.front.team.TeamReq;
import ch.no1hardy.service.front.team.TeamRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TeamControllerTest extends ApiTestBase {
    private final MockMultipartFile flag = new MockMultipartFile("file", "sui.png", "image/png", new byte[]{1, 2, 3});

    private MockHttpServletRequestBuilder createTeam() {
        return post("/team")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Schweiz", "shortName": "SUI", "flag": "flags/sui.png"}
                        """);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /team - answers with the teams in the order of the service")
    void answersWithTeams() throws Exception {
        when(teamService.list()).thenReturn(
                List.of(
                        new TeamRes("team-2", "Deutschland", "GER", "/cdn/flags/ger.png"),
                        new TeamRes("team-1", "Schweiz", "SUI", "/cdn/flags/sui.png")
                )
        );

        mockMvc.perform(get("/team"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": [
                            {"id": "team-2", "name": "Deutschland", "shortName": "GER", "flag": "/cdn/flags/ger.png"},
                            {"id": "team-1", "name": "Schweiz", "shortName": "SUI", "flag": "/cdn/flags/sui.png"}
                          ],
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /team - refuses a user who is not an admin")
    void refusesListForUser() throws Exception {
        assertRefused(get("/team"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /team - parses the create team request sent by the admin frontend")
    void parsesCreateTeamRequest() throws Exception {
        mockMvc.perform(createTeam()).andExpect(status().isOk());

        ArgumentCaptor<TeamReq> captor = ArgumentCaptor.forClass(TeamReq.class);
        verify(teamService).create(captor.capture());
        TeamReq forwarded = captor.getValue();
        assertEquals("Schweiz", forwarded.name());
        assertEquals("SUI", forwarded.shortName());
        assertEquals("flags/sui.png", forwarded.flag());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /team - answers with the created team")
    void answersWithCreatedTeam() throws Exception {
        when(teamService.create(any())).thenReturn(new TeamRes("team-1", "Schweiz", "SUI", "flags/sui.png"));

        mockMvc.perform(createTeam())
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": {"id": "team-1", "name": "Schweiz", "shortName": "SUI", "flag": "flags/sui.png"},
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /team - refuses a user who is not an admin")
    void refusesCreateForUser() throws Exception {
        assertRefused(createTeam());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /team/flag - passes the file on and answers with its URL")
    void uploadsFlag() throws Exception {
        when(teamService.uploadFlag(flag)).thenReturn("/cdn/flags/sui.png");

        mockMvc.perform(multipart("/team/flag").file(flag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("/cdn/flags/sui.png"));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /team/flag - refuses a user who is not an admin")
    void refusesFlagForUser() throws Exception {
        mockMvc.perform(multipart("/team/flag").file(flag)).andExpect(status().isForbidden());

        verifyNoInteractions(teamService);
    }

    private void assertRefused(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isForbidden());

        verifyNoInteractions(teamService);
    }
}

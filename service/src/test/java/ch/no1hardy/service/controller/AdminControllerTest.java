package ch.no1hardy.service.controller;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.front.admin.PointsChangeRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AdminControllerTest extends ApiTestBase {
    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /admin/rescore - should return the changed totals for an admin")
    void shouldRescoreForAdmin() throws Exception {
        PointsChangeRes change = new PointsChangeRes("u1", "hardy", 3, 8);
        when(adminService.rescoreEverything()).thenReturn(List.of(change));

        mockMvc.perform(post("/admin/rescore"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value("u1"))
                .andExpect(jsonPath("$.data[0].username").value("hardy"))
                .andExpect(jsonPath("$.data[0].oldPoints").value(3))
                .andExpect(jsonPath("$.data[0].newPoints").value(8));
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("POST /admin/rescore - should refuse a non-admin")
    void shouldRefuseNonAdmin() throws Exception {
        mockMvc.perform(post("/admin/rescore")).andExpect(status().is4xxClientError());

        verify(adminService, never()).rescoreEverything();
    }

    @Test
    @DisplayName("POST /admin/rescore - should refuse a visitor without a login")
    void shouldRefuseVisitor() throws Exception {
        mockMvc.perform(post("/admin/rescore")).andExpect(status().isForbidden());

        verify(adminService, never()).rescoreEverything();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /admin/rescore - should answer with nothing but the changed totals")
    void shouldAnswerWithNothingButTheChanges() throws Exception {
        when(adminService.rescoreEverything()).thenReturn(List.of(new PointsChangeRes("u1", "hardy", 3, 8)));

        String body = mockMvc.perform(post("/admin/rescore")).andReturn().getResponse().getContentAsString();

        JSONAssert.assertEquals("""
                [{"userId": "u1", "username": "hardy", "oldPoints": 3, "newPoints": 8}]
                """, objectMapper.readTree(body).get("data").toString(), true);
    }
}

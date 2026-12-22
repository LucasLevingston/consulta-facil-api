package com.consultafacil.api.controller;

import com.consultafacil.api.dto.seller.CreateSellerDTO;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SellerControllerIntegrationTest extends ProfessionalControllerTestBase {

    // ── POST /admin/sellers ───────────────────────────────────────────────

    @Test
    void createSeller_returnCreatedForAdmin() throws Exception {
        CreateSellerDTO dto = new CreateSellerDTO();
        dto.setUserId(adminUserId);
        dto.setCommissionRate(new BigDecimal("5.00"));
        dto.setPixKey("admin@pix.com");

        mockMvc.perform(post("/admin/sellers")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.commissionRate", notNullValue()));
    }

    @Test
    void createSeller_forbiddenForNonAdmin() throws Exception {
        CreateSellerDTO dto = new CreateSellerDTO();
        dto.setUserId(adminUserId);
        dto.setCommissionRate(new BigDecimal("5.00"));

        mockMvc.perform(post("/admin/sellers")
                .header("Authorization", "Bearer " + professionalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createSeller_unauthorizedWithNoToken() throws Exception {
        CreateSellerDTO dto = new CreateSellerDTO();
        dto.setUserId(adminUserId);
        dto.setCommissionRate(new BigDecimal("5.00"));

        mockMvc.perform(post("/admin/sellers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createSeller_missingCommissionRateReturnsBadRequest() throws Exception {
        CreateSellerDTO dto = new CreateSellerDTO();
        dto.setUserId(adminUserId);
        // commissionRate is @NotNull — omit it

        mockMvc.perform(post("/admin/sellers")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── GET /admin/sellers ────────────────────────────────────────────────

    @Test
    void listSellers_returnOkForAdmin() throws Exception {
        mockMvc.perform(get("/admin/sellers")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void listSellers_forbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get("/admin/sellers")
                .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void listSellers_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/admin/sellers"))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /admin/sellers/{sellerId} ─────────────────────────────────────

    @Test
    void getSeller_returnOkForAdmin() throws Exception {
        String sellerId = createSeller(adminUserId, "10.00");

        mockMvc.perform(get("/admin/sellers/" + sellerId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(sellerId)));
    }

    @Test
    void getSeller_notFoundForUnknownId() throws Exception {
        mockMvc.perform(get("/admin/sellers/non-existent-seller")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // ── PATCH /admin/sellers/{sellerId}/commission-rate ───────────────────

    @Test
    void updateCommissionRate_returnOkForAdmin() throws Exception {
        String sellerId = createSeller(adminUserId, "10.00");

        mockMvc.perform(patch("/admin/sellers/" + sellerId + "/commission-rate")
                .header("Authorization", "Bearer " + adminToken)
                .param("commissionRate", "15.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionRate", notNullValue()));
    }

    // ── PATCH /admin/sellers/{sellerId}/deactivate and /activate ─────────

    @Test
    void deactivateAndActivateSeller_lifecycle() throws Exception {
        String sellerId = createSeller(adminUserId, "10.00");

        mockMvc.perform(patch("/admin/sellers/" + sellerId + "/deactivate")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", equalTo("INACTIVE")));

        mockMvc.perform(patch("/admin/sellers/" + sellerId + "/activate")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", equalTo("ACTIVE")));
    }

    // ── GET /admin/sellers/{sellerId}/commissions ─────────────────────────

    @Test
    void getSellerCommissions_returnOkForAdmin() throws Exception {
        String sellerId = createSeller(adminUserId, "10.00");

        mockMvc.perform(get("/admin/sellers/" + sellerId + "/commissions")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private String createSeller(String userId, String rate) throws Exception {
        CreateSellerDTO dto = new CreateSellerDTO();
        dto.setUserId(userId);
        dto.setCommissionRate(new BigDecimal(rate));

        String response = mockMvc.perform(post("/admin/sellers")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).get("id").asText();
    }
}

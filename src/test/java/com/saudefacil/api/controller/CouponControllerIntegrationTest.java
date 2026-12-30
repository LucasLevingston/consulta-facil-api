package com.saudefacil.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CouponControllerIntegrationTest extends CouponControllerTestBase {

    // ── POST /admin/billing/coupons/codes ─────────────────────────────────

    @Test
    void adminCreateCoupon_adminCanCreate_returns201() throws Exception {
        String id = createCouponAndGetId("TESTCOUPON20");
        org.assertj.core.api.Assertions.assertThat(id).isNotBlank();
    }

    @Test
    void adminCreateCoupon_requiresAdminRole_returns403() throws Exception {
        com.saudefacil.api.dto.coupon.CreateCouponDTO dto =
                new com.saudefacil.api.dto.coupon.CreateCouponDTO();
        dto.setCode("FORBID01");
        dto.setDescription("Forbidden");
        dto.setType(com.saudefacil.domain.enums.CouponType.PERCENT);
        dto.setValue(new BigDecimal("5.00"));

        mockMvc.perform(post("/admin/billing/coupons/codes")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCreateCoupon_requiresAuth_returns401() throws Exception {
        com.saudefacil.api.dto.coupon.CreateCouponDTO dto =
                new com.saudefacil.api.dto.coupon.CreateCouponDTO();
        dto.setCode("NOAUTH01");
        dto.setType(com.saudefacil.domain.enums.CouponType.PERCENT);
        dto.setValue(new BigDecimal("5.00"));

        mockMvc.perform(post("/admin/billing/coupons/codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCreateCoupon_missingCode_returns400() throws Exception {
        com.saudefacil.api.dto.coupon.CreateCouponDTO dto =
                new com.saudefacil.api.dto.coupon.CreateCouponDTO();
        dto.setCode("");
        dto.setType(com.saudefacil.domain.enums.CouponType.PERCENT);
        dto.setValue(new BigDecimal("5.00"));

        mockMvc.perform(post("/admin/billing/coupons/codes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ── GET /admin/billing/coupons/codes ──────────────────────────────────

    @Test
    void adminListCoupons_adminCanList_returns200() throws Exception {
        createCouponAndGetId("LISTCOUPON1");

        mockMvc.perform(get("/admin/billing/coupons/codes")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)))
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void adminListCoupons_requiresAdminRole_returns403() throws Exception {
        mockMvc.perform(get("/admin/billing/coupons/codes")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminListCoupons_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/admin/billing/coupons/codes"))
                .andExpect(status().isUnauthorized());
    }

    // ── PATCH /admin/billing/coupons/codes/{id} ───────────────────────────

    @Test
    void adminUpdateCoupon_adminCanUpdate_returns200() throws Exception {
        String couponId = createCouponAndGetId("UPDATEME01");

        com.saudefacil.api.dto.coupon.UpdateCouponDTO update =
                new com.saudefacil.api.dto.coupon.UpdateCouponDTO();
        update.setDescription("Updated description");

        mockMvc.perform(patch("/admin/billing/coupons/codes/" + couponId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(couponId)));
    }

    @Test
    void adminUpdateCoupon_requiresAdminRole_returns403() throws Exception {
        String couponId = createCouponAndGetId("UPDATEFBD1");

        com.saudefacil.api.dto.coupon.UpdateCouponDTO update =
                new com.saudefacil.api.dto.coupon.UpdateCouponDTO();
        update.setDescription("Forbidden update");

        mockMvc.perform(patch("/admin/billing/coupons/codes/" + couponId)
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUpdateCoupon_nonExistentId_returns4xx() throws Exception {
        com.saudefacil.api.dto.coupon.UpdateCouponDTO update =
                new com.saudefacil.api.dto.coupon.UpdateCouponDTO();
        update.setDescription("No coupon here");

        mockMvc.perform(patch("/admin/billing/coupons/codes/non-existent-coupon")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().is4xxClientError());
    }

    // ── GET /admin/billing/coupons ────────────────────────────────────────

    @Test
    void adminListAllUsages_adminCanListEmpty_returns200() throws Exception {
        mockMvc.perform(get("/admin/billing/coupons")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void adminListAllUsages_requiresAdminRole_returns403() throws Exception {
        mockMvc.perform(get("/admin/billing/coupons")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    // ── GET /admin/billing/coupons/{couponId}/usages ──────────────────────

    @Test
    void adminListUsagesByCoupon_adminCanList_returns200() throws Exception {
        String couponId = createCouponAndGetId("USAGECPN01");

        mockMvc.perform(get("/admin/billing/coupons/" + couponId + "/usages")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void adminListUsagesByCoupon_requiresAdminRole_returns403() throws Exception {
        mockMvc.perform(get("/admin/billing/coupons/some-id/usages")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    // ── POST /billing/coupons/validate ────────────────────────────────────

    @Test
    void validate_validCoupon_returnsValidResult() throws Exception {
        createCouponAndGetId("VALID10");

        Map<String, Object> body = Map.of(
                "code", "VALID10",
                "userId", patientUserId,
                "amount", "100.00");

        mockMvc.perform(post("/billing/coupons/validate")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", equalTo(true)))
                .andExpect(jsonPath("$.couponCode", equalTo("VALID10")));
    }

    @Test
    void validate_unknownCoupon_returnsInvalidResult() throws Exception {
        // Unknown coupon code → 200 with valid=false (not a 404)
        Map<String, Object> body = Map.of(
                "code", "UNKNOWNCOUPON",
                "userId", patientUserId,
                "amount", "100.00");

        mockMvc.perform(post("/billing/coupons/validate")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid", equalTo(false)));
    }

    @Test
    void validate_requiresAuth_returns401() throws Exception {
        Map<String, Object> body = Map.of(
                "code", "NOAUTH",
                "userId", patientUserId,
                "amount", "100.00");

        mockMvc.perform(post("/billing/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    // ── GET /billing/coupons/history ──────────────────────────────────────

    @Test
    void history_authenticatedUser_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/billing/coupons/history")
                        .param("userId", patientUserId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void history_requiresAuth_returns401() throws Exception {
        mockMvc.perform(get("/billing/coupons/history")
                        .param("userId", patientUserId))
                .andExpect(status().isUnauthorized());
    }

    // ── POST /billing/coupons/apply ───────────────────────────────────────

    @Test
    void apply_validCoupon_returns200() throws Exception {
        createCouponAndGetId("APPLY10");

        Map<String, Object> body = Map.of(
                "code", "APPLY10",
                "userId", patientUserId,
                "amount", "100.00");

        mockMvc.perform(post("/billing/coupons/apply")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.couponCode", equalTo("APPLY10")));
    }

    @Test
    void apply_requiresAuth_returns401() throws Exception {
        Map<String, Object> body = Map.of(
                "code", "NOAUTH",
                "userId", patientUserId,
                "amount", "100.00");

        mockMvc.perform(post("/billing/coupons/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apply_unknownCoupon_returns4xx() throws Exception {
        Map<String, Object> body = Map.of(
                "code", "DOESNOTEXIST",
                "userId", patientUserId,
                "amount", "50.00");

        mockMvc.perform(post("/billing/coupons/apply")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().is4xxClientError());
    }

}


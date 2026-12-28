package com.consultafacil.api.controller;

import com.consultafacil.api.dto.billing.payment.CreateBillingPaymentDTO;
import com.consultafacil.domain.enums.PaymentType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BillingPaymentControllerIntegrationTest extends BillingPaymentControllerTestBase {

    private CreateBillingPaymentDTO validDto() {
        CreateBillingPaymentDTO dto = new CreateBillingPaymentDTO();
        dto.setPaymentType(PaymentType.CONSULTATION);
        dto.setAmount(new BigDecimal("150.00"));
        dto.setPayerId(patientUserId);
        dto.setPayerName("Billing Patient");
        dto.setPayerEmail("billing-patient@example.com");
        dto.setDescription("Test consultation payment");
        return dto;
    }

    @Test
    void createPayment_returnsOkWithValidPayload() throws Exception {
        // The endpoint is protected by anyRequest().authenticated()
        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.paymentType", equalTo("CONSULTATION")))
                .andExpect(jsonPath("$.amount", equalTo(150.00)));
    }

    @Test
    void createPayment_requiresAuth() throws Exception {
        mockMvc.perform(post("/billing/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createPayment_forbiddenForPatient() throws Exception {
        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isForbidden());
    }

    @Test
    void createPayment_returns400WhenAmountMissing() throws Exception {
        CreateBillingPaymentDTO dto = new CreateBillingPaymentDTO();
        dto.setPaymentType(PaymentType.CONSULTATION);
        // amount not set
        dto.setPayerId(patientUserId);

        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createPayment_returns400WhenPaymentTypeMissing() throws Exception {
        CreateBillingPaymentDTO dto = new CreateBillingPaymentDTO();
        dto.setAmount(new BigDecimal("100.00"));
        dto.setPayerId(patientUserId);

        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void getById_returns404ForNonExistentPaymentWhenAdmin() throws Exception {
        mockMvc.perform(get("/billing/payments/non-existent-id")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getById_returns403ForNonExistentPaymentWhenNotOwner() throws Exception {
        // Existence is not disclosed to non-owners: unknown ids are denied like foreign ones
        mockMvc.perform(get("/billing/payments/non-existent-id")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getById_requiresAuth() throws Exception {
        mockMvc.perform(get("/billing/payments/any-id"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getById_returnsPaymentWhenExists() throws Exception {
        // Create first
        String createResp = mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String id = objectMapper.readTree(createResp).get("id").asText();

        mockMvc.perform(get("/billing/payments/" + id)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(id)));
    }

    @Test
    void myPayments_requiresAuth() throws Exception {
        mockMvc.perform(get("/billing/payments/me")
                        .param("payerId", patientUserId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myPayments_returnsListForPayer() throws Exception {
        // Create a payment first
        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDto())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/billing/payments/me")
                        .header("Authorization", "Bearer " + patientToken)
                        .param("payerId", patientUserId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void adminListAll_returnsListAsAdmin() throws Exception {
        mockMvc.perform(get("/admin/billing/payments")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void adminListAll_requiresAdmin() throws Exception {
        mockMvc.perform(get("/admin/billing/payments")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminListAll_requiresAuth() throws Exception {
        mockMvc.perform(get("/admin/billing/payments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void webhook_unknownPaymentReturns200WithoutCallingMercadoPago() throws Exception {
        // Public route; the signed data.id (query param) is looked up first. No billing payment has
        // this id, so the webhook is acknowledged with 200 and the body fields are ignored.
        Map<String, Object> payload = Map.of(
                "data", Map.of("id", "gw-test-123"),
                "gateway_payment_id", "gw-test-123",
                "status", "PAID");

        mockMvc.perform(post("/billing/payments/webhook")
                        .param("data.id", "gw-test-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk());
    }

    @Test
    void webhook_isPublicWithoutJwt_andRequiresDataId() throws Exception {
        // No JWT is needed to reach the route (it is not 401 from the security chain). With the test
        // profile's signature skip there is no data.id to act on, so the request is rejected with 400.
        mockMvc.perform(post("/billing/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void webhook_getIsNotPermitted() throws Exception {
        mockMvc.perform(get("/billing/payments/webhook"))
                .andExpect(status().isUnauthorized());
    }
}

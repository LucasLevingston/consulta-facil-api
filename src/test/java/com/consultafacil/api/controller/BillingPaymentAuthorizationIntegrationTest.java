package com.consultafacil.api.controller;

import com.consultafacil.api.dto.billing.payment.CreateBillingPaymentDTO;
import com.consultafacil.domain.enums.OwnerType;
import com.consultafacil.domain.enums.PaymentType;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Ownership rules for /billing/payments routes: payer, recipient owner (doctor), admin, and strangers. */
class BillingPaymentAuthorizationIntegrationTest extends BillingPaymentControllerTestBase {

    private String otherToken;
    private String doctorToken;
    private String doctorUserId;

    @BeforeEach
    void setUpActors() throws Exception {
        registerUser("Other Patient", "other-patient@example.com", "otherpass1",
                "41122233355", "11999993333");
        otherToken = loginAndGetToken("other-patient@example.com", "otherpass1");

        doctorUserId = registerUser("Billing Doctor", "billing-doctor@example.com", "doctorpass1",
                "41122233366", "11999994444");
        promoteTo(doctorUserId, UserRole.PROFESSIONAL);
        doctorToken = loginAndGetToken("billing-doctor@example.com", "doctorpass1");
    }

    private CreateBillingPaymentDTO paymentToDoctor() {
        CreateBillingPaymentDTO dto = new CreateBillingPaymentDTO();
        dto.setPaymentType(PaymentType.CONSULTATION);
        dto.setAmount(new BigDecimal("150.00"));
        dto.setPayerId(patientUserId);
        dto.setOwnerType(OwnerType.DOCTOR);
        dto.setOwnerId(doctorUserId);
        return dto;
    }

    private String createPaymentToDoctor() throws Exception {
        String resp = mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentToDoctor())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).get("id").asText();
    }

    @Test
    void getById_allowsPayerRecipientAndAdmin_deniesStranger() throws Exception {
        String id = createPaymentToDoctor();
        String url = "/billing/payments/" + id;

        mockMvc.perform(get(url).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(url).header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
        mockMvc.perform(get(url).header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
        mockMvc.perform(get(url).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void myPayments_returnsOnlyCallersPayments() throws Exception {
        String id = createPaymentToDoctor();

        mockMvc.perform(get("/billing/payments/me").header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/billing/payments/me").header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", equalTo(id)));
    }

    @Test
    void myPayments_acceptsMatchingPayerId_andRejectsForeignPayerIdWith403() throws Exception {
        createPaymentToDoctor();

        mockMvc.perform(get("/billing/payments/me")
                        .header("Authorization", "Bearer " + patientToken)
                        .param("payerId", patientUserId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/billing/payments/me")
                        .header("Authorization", "Bearer " + otherToken)
                        .param("payerId", patientUserId))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancel_allowsPayerAndAdmin_deniesRecipientAndStranger() throws Exception {
        String id = createPaymentToDoctor();
        String url = "/billing/payments/" + id + "/cancel";

        mockMvc.perform(post(url).header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    @Test
    void refund_allowsRecipientAndAdmin_neverPayerOrStranger() throws Exception {
        String id = createPaymentToDoctor();
        String url = "/billing/payments/" + id + "/refund";

        mockMvc.perform(post(url).header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void create_forbiddenForPatientAndRecipientDoctor() throws Exception {
        String body = objectMapper.writeValueAsString(paymentToDoctor());

        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/billing/payments")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }
}

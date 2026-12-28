package com.consultafacil.api.controller;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RBAC enforcement tests for PHI-sensitive patient endpoints.
 * Extends PatientProfileControllerTestBase which bootstraps patient and professional users.
 */
class RbacEnforcementTest extends PatientProfileControllerTestBase {

    // ── GET /patients/{id} ────────────────────────────────────────────────

    @Test
    void getPatientById_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getPatientById_okForOwnPatient() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    @Test
    void getPatientById_forbiddenForOtherPatient() throws Exception {
        // doctorUserId is a PROFESSIONAL; test a cross-patient scenario:
        // patientToken cannot read a different patient's profile
        mockMvc.perform(get("/patients/" + doctorUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getPatientById_okForProfessional() throws Exception {
        bookAppointmentWithDoctor();
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    // ── GET /patients/{id}/medical-records ────────────────────────────────

    @Test
    void getMedicalRecords_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMedicalRecords_forbiddenForPatientRole() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMedicalRecords_okForProfessional() throws Exception {
        bookAppointmentWithDoctor();
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }
}

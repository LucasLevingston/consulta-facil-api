package com.consultafacil.api.controller;

import com.consultafacil.api.dto.patient.EmergencyContactDTO;
import com.consultafacil.api.dto.patient.PatientVaccineDTO;
import com.consultafacil.domain.enums.EmergencyContactRelationship;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PatientProfileControllerIntegrationTest extends PatientProfileControllerTestBase {

    // ── /patients/me ─────────────────────────────────────────────────────

    @Test
    void getMyProfile_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/patients/me")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    @Test
    void getMyProfile_forbiddenForDoctor() throws Exception {
        mockMvc.perform(get("/patients/me")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMyProfile_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/patients/me"))
                .andExpect(status().isUnauthorized());
    }

    // ── /patients/{userId} ───────────────────────────────────────────────

    @Test
    void getPatientProfileById_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    @Test
    void getPatientProfileById_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId))
                .andExpect(status().isUnauthorized());
    }

    // ── PUT /patients/me ─────────────────────────────────────────────────

    @Test
    void updateMyProfile_returnOkForPatient() throws Exception {
        mockMvc.perform(put("/patients/me")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bloodType\": \"A+\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateMyProfile_forbiddenForDoctor() throws Exception {
        mockMvc.perform(put("/patients/me")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bloodType\": \"A+\"}"))
                .andExpect(status().isForbidden());
    }

    // ── /patients/{userId}/medical-records ───────────────────────────────

    @Test
    void getMedicalRecords_forbiddenForPatient() throws Exception {
        // PHI endpoint requires PROFESSIONAL or ADMIN — PATIENT gets 403
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMedicalRecords_okForDoctor() throws Exception {
        bookAppointmentWithDoctor();
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void getMedicalRecords_unauthorizedWithNoToken() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records"))
                .andExpect(status().isUnauthorized());
    }

    // ── /patients/me/emergency-contacts ──────────────────────────────────

    @Test
    void listEmergencyContacts_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/patients/me/emergency-contacts")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void addEmergencyContact_returnOkForPatient() throws Exception {
        EmergencyContactDTO dto = new EmergencyContactDTO(
                null, "Maria Silva", "11988887777", "maria@example.com",
                EmergencyContactRelationship.MOTHER);

        String response = mockMvc.perform(post("/patients/me/emergency-contacts")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalTo("Maria Silva")))
                .andExpect(jsonPath("$.phone", equalTo("11988887777")))
                .andReturn().getResponse().getContentAsString();

        String contactId = objectMapper.readTree(response).get("id").asText();

        mockMvc.perform(delete("/patients/me/emergency-contacts/" + contactId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void addEmergencyContact_missingNameReturnsBadRequest() throws Exception {
        EmergencyContactDTO dto = new EmergencyContactDTO(null, null, "11988887777", null, null);

        mockMvc.perform(post("/patients/me/emergency-contacts")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void emergencyContacts_forbiddenForDoctor() throws Exception {
        mockMvc.perform(get("/patients/me/emergency-contacts")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    // ── /patients/me/vaccines ─────────────────────────────────────────────

    @Test
    void listVaccines_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/patients/me/vaccines")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void addAndDeleteVaccine_lifecycle() throws Exception {
        PatientVaccineDTO dto = new PatientVaccineDTO(
                null, "Covid-19", "1a dose", LocalDate.of(2021, 6, 15), null);

        String response = mockMvc.perform(post("/patients/me/vaccines")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vaccineName", equalTo("Covid-19")))
                .andReturn().getResponse().getContentAsString();

        String vaccineId = objectMapper.readTree(response).get("id").asText();

        mockMvc.perform(delete("/patients/me/vaccines/" + vaccineId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void addVaccine_missingNameReturnsBadRequest() throws Exception {
        PatientVaccineDTO dto = new PatientVaccineDTO(null, null, null, null, null);

        mockMvc.perform(post("/patients/me/vaccines")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void vaccines_forbiddenForDoctor() throws Exception {
        mockMvc.perform(get("/patients/me/vaccines")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    // ── /patients/me/documents ────────────────────────────────────────────

    @Test
    void listDocuments_returnOkForPatient() throws Exception {
        mockMvc.perform(get("/patients/me/documents")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }

    @Test
    void listDocuments_forbiddenForDoctor() throws Exception {
        mockMvc.perform(get("/patients/me/documents")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    // ── /patients/professional/{userId} ──────────────────────────────────

    @Test
    void getProfessionalPatients_returnOkForDoctor() throws Exception {
        mockMvc.perform(get("/patients/professional/" + doctorUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void getProfessionalPatients_forbiddenForPatient() throws Exception {
        mockMvc.perform(get("/patients/professional/" + doctorUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }
}

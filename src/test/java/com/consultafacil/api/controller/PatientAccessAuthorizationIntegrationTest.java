package com.consultafacil.api.controller;

import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end checks of the professional–patient link rule against the real JPQL query.
 * Rule: a professional may read a patient's profile or medical records only with at least one
 * non-CANCELED, non-walk-in appointment between them. Admin keeps access; a patient reads only
 * their own profile.
 */
class PatientAccessAuthorizationIntegrationTest extends PatientProfileControllerTestBase {

    private String otherPatientToken;
    private String otherPatientUserId;
    private String adminToken;

    @BeforeEach
    void setUpExtraUsers() throws Exception {
        CreateUserDTO otherPatient = CreateUserDTO.builder()
                .name("Other Patient").email("other.patient@example.com").password("other123")
                .cpf("55566677788").phone("11666666666")
                .birthDate(LocalDate.of(1992, 3, 3)).gender(Gender.MALE).build();
        String otherReg = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(otherPatient)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        otherPatientUserId = objectMapper.readTree(otherReg).get("id").asText();
        otherPatientToken = loginAndGetToken("other.patient@example.com", "other123");

        CreateUserDTO admin = CreateUserDTO.builder()
                .name("Admin User").email("admin@example.com").password("admin123")
                .cpf("44455566677").phone("11555555555")
                .birthDate(LocalDate.of(1985, 7, 7)).gender(Gender.MALE).build();
        String adminReg = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(admin)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String adminUserId = objectMapper.readTree(adminReg).get("id").asText();
        User adminUser = userRepository.findById(adminUserId).orElseThrow();
        adminUser.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(adminUser);
        adminToken = loginAndGetToken("admin@example.com", "admin123");
    }

    // ── GET /patients/{userId} ────────────────────────────────────────────

    @Test
    void profile_professionalWithoutAppointment_isForbidden() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void profile_professionalWithAppointment_isOk() throws Exception {
        bookAppointmentWithDoctor();
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void profile_professionalWithOnlyCancelledAppointment_isForbidden() throws Exception {
        String appointmentId = bookAppointmentWithDoctor();
        cancelAppointmentAsPatient(appointmentId);
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void profile_patientReadingOwnProfile_isOk() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk());
    }

    @Test
    void profile_patientReadingOtherPatient_isForbidden() throws Exception {
        mockMvc.perform(get("/patients/" + otherPatientUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void profile_admin_isOk() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void profile_professionalWithProfileIdInsteadOfUserId_isForbidden() throws Exception {
        // Profile id is not a user id; no appointment is linked to that string, so access is denied.
        mockMvc.perform(get("/patients/" + professionalProfileId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    // ── GET /patients/{userId}/medical-records ────────────────────────────

    @Test
    void medicalRecords_professionalWithoutAppointment_isForbidden() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void medicalRecords_professionalWithAppointment_isOk() throws Exception {
        bookAppointmentWithDoctor();
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void medicalRecords_professionalWithOnlyCancelledAppointment_isForbidden() throws Exception {
        String appointmentId = bookAppointmentWithDoctor();
        cancelAppointmentAsPatient(appointmentId);
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void medicalRecords_admin_isOk() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void medicalRecords_patientReadingOwnRecord_isForbidden() throws Exception {
        // Existing product rule: this endpoint is professional/admin only.
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    // ── GET /patients/professional/{userId} ───────────────────────────────

    @Test
    void professionalPatientList_ownUserId_isOk() throws Exception {
        mockMvc.perform(get("/patients/professional/" + doctorUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }

    @Test
    void professionalPatientList_otherUserId_isForbidden() throws Exception {
        mockMvc.perform(get("/patients/professional/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    // ── PUT /patients/{userId}/medical-records ────────────────────────────

    @Test
    void updateMedicalRecords_otherPatient_isForbidden() throws Exception {
        mockMvc.perform(put("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + otherPatientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isForbidden());
    }
}

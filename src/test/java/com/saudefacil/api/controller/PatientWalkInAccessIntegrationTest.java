package com.saudefacil.api.controller;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.repository.patient.PatientProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A walk-in registration (source WALK_IN) must not be a care link: a professional whose only
 * appointment with a patient is a walk-in cannot read that patient's profile or medical records.
 */
class PatientWalkInAccessIntegrationTest extends PatientProfileControllerTestBase {

    @Autowired private PatientProfileRepository patientProfileRepository;

    @BeforeEach
    void registerWalkInOnly() throws Exception {
        String patientProfileId = patientProfileRepository.findByUserId(patientUserId).orElseThrow().getId();

        // Walk-in registration requires an ACTIVE professional; new profiles start in PENDING_REVIEW.
        ProfessionalProfile professional = professionalProfileRepository.findById(professionalProfileId).orElseThrow();
        professional.setStatus(ProfessionalProfileStatus.ACTIVE);
        professionalProfileRepository.saveAndFlush(professional);

        CreateWalkInAppointmentDTO dto = new CreateWalkInAppointmentDTO();
        dto.setPatientId(patientProfileId);
        dto.setPatientCpf("12345678901");
        dto.setPatientBirthDate(LocalDate.of(1990, 1, 1));
        dto.setProfessionalId(professionalProfileId);
        dto.setPerformedAt(LocalDateTime.now().minusHours(2));
        dto.setPaymentStatus(AppointmentPaymentStatus.FREE);
        dto.setReason("Atendimento de balcão");

        mockMvc.perform(post("/appointments/walk-in")
                .header("Authorization", "Bearer " + doctorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());
    }

    @Test
    void walkInOnly_professionalCannotReadPatientProfile() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void walkInOnly_professionalCannotReadMedicalRecords() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void walkInOnly_professionalListsOnlyTheWalkInTheyRegistered() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(1)))
                .andExpect(jsonPath("$.content[0].professionalId", equalTo(professionalProfileId)));
    }

    @Test
    void walkInPlusOnlineBooking_professionalReadsProfileAndRecords() throws Exception {
        bookAppointmentWithDoctor();

        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk());
    }
}

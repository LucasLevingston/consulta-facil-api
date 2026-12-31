package com.saudefacil.api.controller;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Prescription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.repository.prescription.PrescriptionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Removing an appointment hides it, and what hangs from it, without removing any row. */
class ArchivedAppointmentIntegrationTest extends PrescriptionControllerTestBase {

    @Autowired private PrescriptionRepository prescriptions;
    @Autowired private AppointmentRepositoryPort appointmentPort;

    @Test
    void archivedAppointment_leavesScreensAndKeepsClinicalRecords() throws Exception {
        Appointment appointment = appointmentRepository.findById(appointmentId).orElseThrow();
        String prescriptionId = prescriptions.saveAndFlush(Prescription.builder()
                .appointment(appointment).professional(appointment.getProfessional())
                .patient(appointment.getPatient()).medications("Medicamento de teste")
                .pdfUrl("prescriptions/test.pdf").build()).getId();
        String profileId = appointment.getPatient().getId();

        mockMvc.perform(delete("/appointments/" + appointmentId).header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/appointments/" + appointmentId).header("Authorization", bearer(patientToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/appointments/patient/" + patientUserId).header("Authorization", bearer(patientToken)))
                .andExpect(jsonPath("$.content", hasSize(0)));
        mockMvc.perform(get("/prescriptions/appointment/" + appointmentId)
                        .header("Authorization", bearer(professionalToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/prescriptions/" + prescriptionId + "/download")
                        .header("Authorization", bearer(patientToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/prescriptions/mine").header("Authorization", bearer(patientToken)))
                .andExpect(jsonPath("$.content", hasSize(0)));

        assertThat(appointmentRepository.findById(appointmentId)).get().matches(Appointment::isArchived);
        assertThat(prescriptions.findById(prescriptionId)).isPresent();
        assertThat(appointmentPort.findByPatientIdIncludingArchived(profileId)).hasSize(1);
    }

    private String adminToken() throws Exception {
        String id = registerUser("Archive Admin", "archive-admin@example.com", "archiveadm1",
                "31000000800", "11999993333");
        User admin = userRepository.findById(id).orElseThrow();
        admin.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(admin);
        return loginAndGetToken("archive-admin@example.com", "archiveadm1");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}

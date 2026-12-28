package com.consultafacil.api.controller;

import com.consultafacil.api.dto.appointment.CreateAppointmentDTO;
import com.consultafacil.api.dto.user.CreateUserDTO;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Gender;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Scope of the appointment listings:
 * - GET /appointments/patient/{userId}: patient sees own; admin all; professional only the
 *   appointments booked with themselves.
 * - GET /appointments/professional/{id}: admin any; professional only their own profile.
 * Base fixture: patient "patient@example.com" and doctor "doctor@example.com" (PROFESSIONAL,
 * profile {@code professionalProfileId}).
 */
class AppointmentListScopeIntegrationTest extends AppointmentControllerIntegrationTestBase {

    private String otherToken;
    private String otherProfileId;
    private String platformAdminToken;

    @BeforeEach
    void setUpSecondProfessionalAndAdmin() throws Exception {
        CreateUserDTO otherDoctor = CreateUserDTO.builder()
                .name("Other Doctor").email("other.doctor@example.com").password("other123")
                .cpf("33344455566").phone("11777777777")
                .birthDate(LocalDate.of(1980, 2, 2)).gender(Gender.FEMALE).build();
        String otherDoctorUserId = register(otherDoctor);
        User otherDoctorUser = userRepository.findById(otherDoctorUserId).orElseThrow();
        otherDoctorUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(otherDoctorUser);
        otherProfileId = professionalProfileRepository.saveAndFlush(ProfessionalProfile.builder()
                .user(otherDoctorUser).specialty(Specialty.NEUROLOGIA).licenseNumber("CRM-RJ-22222").status(com.consultafacil.domain.enums.ProfessionalProfileStatus.ACTIVE).build()).getId();
        otherToken = login("other.doctor@example.com", "other123");

        CreateUserDTO admin = CreateUserDTO.builder()
                .name("Platform Admin").email("platform.admin@example.com").password("admin123")
                .cpf("22233344455").phone("11666666666")
                .birthDate(LocalDate.of(1985, 7, 7)).gender(Gender.MALE).build();
        String adminUserId = register(admin);
        User adminUser = userRepository.findById(adminUserId).orElseThrow();
        adminUser.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(adminUser);
        platformAdminToken = login("platform.admin@example.com", "admin123");

        // Patient has two appointments with doctor A (professionalProfileId) and one with doctor B.
        book(professionalProfileId, 3);
        book(professionalProfileId, 4);
        book(otherProfileId, 5);
    }

    private void book(String professionalId, int daysAhead) throws Exception {
        CreateAppointmentDTO dto = CreateAppointmentDTO.builder()
                .professionalId(professionalId)
                .scheduledAt(LocalDateTime.now().plusDays(daysAhead))
                .reason("Consulta")
                .build();
        mockMvc.perform(post("/appointments")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated());
    }

    // ── GET /appointments/patient/{userId} ────────────────────────────────

    @Test
    void patientList_patientSeesAllOwnAppointments() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(3)));
    }

    @Test
    void patientList_professionalSeesOnlyAppointmentsWithThemselves() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(2)))
                .andExpect(jsonPath("$.content[0].professionalId", equalTo(professionalProfileId)))
                .andExpect(jsonPath("$.content[1].professionalId", equalTo(professionalProfileId)));
    }

    @Test
    void patientList_otherProfessionalSeesOnlyTheirOwnAppointment() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(1)))
                .andExpect(jsonPath("$.content[0].professionalId", equalTo(otherProfileId)));
    }

    @Test
    void patientList_professionalPaginationCountsOnlyTheirAppointments() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .param("size", "1").param("page", "1")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(2)))
                .andExpect(jsonPath("$.totalPages", equalTo(2)))
                .andExpect(jsonPath("$.content.length()", equalTo(1)));
    }

    @Test
    void patientList_platformAdminSeesAll() throws Exception {
        mockMvc.perform(get("/appointments/patient/" + patientUserId)
                .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(3)));
    }

    // ── GET /appointments/professional/{id} ───────────────────────────────

    @Test
    void professionalList_ownProfileIsAllowed() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + professionalProfileId)
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(2)));
    }

    @Test
    void professionalList_anotherProfessionalsProfileIsForbidden() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + professionalProfileId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void professionalList_platformAdminCanReadAnyProfile() throws Exception {
        mockMvc.perform(get("/appointments/professional/" + otherProfileId)
                .header("Authorization", "Bearer " + platformAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", equalTo(1)));
    }
}

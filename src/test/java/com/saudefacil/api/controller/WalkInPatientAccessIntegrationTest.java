package com.saudefacil.api.controller;

import com.saudefacil.SaudeFacilApplication;
import com.saudefacil.api.dto.auth.LoginRequestDTO;
import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.repository.appointment.AppointmentRepository;
import com.saudefacil.domain.repository.patient.PatientProfileRepository;
import com.saudefacil.domain.repository.professional.profile.ProfessionalProfileRepository;
import com.saudefacil.domain.repository.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Registering a walk-in by CPF must not open the patient's clinical data to the professional. */
@SpringBootTest(classes = SaudeFacilApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"spring.profiles.active=test"})
@Transactional
class WalkInPatientAccessIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfessionalProfileRepository professionalProfileRepository;
    @Autowired private PatientProfileRepository patientProfileRepository;
    @Autowired private AppointmentRepository appointmentRepository;

    @Test
    void walkInByCpf_doesNotGrantAccessToPatientData() throws Exception {
        String patientUserId = register("walkin.patient@test.com", "30000000116");

        String professionalUserId = register("walkin.doctor@test.com", "30000000002");
        User doctor = userRepository.findById(professionalUserId).orElseThrow();
        doctor.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(doctor);
        ProfessionalProfile profile = professionalProfileRepository.saveAndFlush(ProfessionalProfile.builder()
                .user(doctor)
                .specialty(Specialty.CIRURGIA_GERAL)
                .licenseNumber("CRM-SP-30002")
                .status(ProfessionalProfileStatus.ACTIVE)
                .build());
        String token = login("walkin.doctor@test.com");

        mockMvc.perform(post("/appointments/walk-in")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "professionalId", profile.getId(),
                                "patientName", "Pessoa Teste",
                                "patientCpf", "300.000.001-16",
                                "patientBirthDate", "1990-01-01",
                                "performedAt", LocalDateTime.now().minusDays(1).withNano(0).toString(),
                                "paymentStatus", "FREE"))))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.patientId")
                        .value(patientProfileRepository.findByUserId(patientUserId).orElseThrow().getId()));

        mockMvc.perform(get("/patients/{userId}", patientUserId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/patients/{userId}/medical-records", patientUserId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // Control: a booked appointment is what opens the profile.
        appointmentRepository.saveAndFlush(Appointment.schedule(
                patientProfileRepository.findByUserId(patientUserId).orElseThrow(), profile,
                LocalDateTime.now().plusDays(1), "Consulta", null, AppointmentModality.IN_PERSON,
                null, null, null));
        mockMvc.perform(get("/patients/{userId}", patientUserId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String register(String email, String cpf) throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                                .name("Pessoa Teste")
                                .email(email)
                                .password("pass1234")
                                .cpf(cpf)
                                .birthDate(LocalDate.of(1990, 1, 1))
                                .build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private String login(String email) throws Exception {
        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                LoginRequestDTO.builder().email(email).password("pass1234").build())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }
}

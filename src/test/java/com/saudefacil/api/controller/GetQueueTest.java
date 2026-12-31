package com.saudefacil.api.controller;

import com.saudefacil.api.dto.user.CreateUserDTO;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ClinicMemberId;
import com.saudefacil.domain.entity.ClinicReceptionist;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.Gender;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.repository.clinic.ClinicMemberRepository;
import com.saudefacil.domain.repository.clinic.ClinicReceptionistRepository;
import com.saudefacil.domain.repository.clinic.ClinicRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * GetQueueService — GET /appointments/queue.
 */
class GetQueueTest extends QueueAndCheckInTestBase {

    @Autowired private ClinicRepository clinicRepository;
    @Autowired private ClinicMemberRepository clinicMemberRepository;
    @Autowired private ClinicReceptionistRepository clinicReceptionistRepository;

    @Test
    void testReceptionistSeesOnlyQueueOfClinicsTheyWorkAt() throws Exception {
        // Clinic A: the base professional is a member; the receptionist works there.
        User ownerUser = userRepository.findById(professionalUserId).orElseThrow();
        Clinic clinicA = clinicRepository.saveAndFlush(Clinic.builder().name("Clinic A").owner(ownerUser).build());
        ProfessionalProfile profileA = professionalProfileRepository.findById(professionalProfileId).orElseThrow();
        clinicMemberRepository.saveAndFlush(ClinicMember.builder()
                .id(new ClinicMemberId(clinicA.getId(), professionalProfileId))
                .clinic(clinicA).professionalProfile(profileA).build());

        // Clinic B: a different professional, who does not work in clinic A.
        ProfessionalProfile profileB = createOtherProfessional();
        Clinic clinicB = clinicRepository.saveAndFlush(Clinic.builder().name("Clinic B").owner(ownerUser).build());
        clinicMemberRepository.saveAndFlush(ClinicMember.builder()
                .id(new ClinicMemberId(clinicB.getId(), profileB.getId()))
                .clinic(clinicB).professionalProfile(profileB).build());

        createAppointment(AppointmentStatus.CHECKED_IN);            // clinic A
        createAppointmentFor(profileB, AppointmentStatus.CHECKED_IN); // clinic B

        User recep = createReceptionistUser();
        clinicReceptionistRepository.saveAndFlush(ClinicReceptionist.builder()
                .id(UUID.randomUUID().toString()).clinic(clinicA).user(recep).build());
        String recepToken = loginToken("queue.recep@test.com", "password1");

        mockMvc.perform(get("/appointments/queue")
                .header("Authorization", "Bearer " + recepToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].professionalId").value(professionalProfileId));
    }

    @Test
    void testReceptionistWithNoClinicSeesEmptyQueue() throws Exception {
        createAppointment(AppointmentStatus.CHECKED_IN);
        createReceptionistUser();
        String recepToken = loginToken("queue.recep@test.com", "password1");

        mockMvc.perform(get("/appointments/queue")
                .header("Authorization", "Bearer " + recepToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private User createReceptionistUser() throws Exception {
        String resp = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                        .name("Queue Recep").email("queue.recep@test.com").password("password1")
                        .cpf("31000002691").phone("11944444444")
                        .birthDate(LocalDate.of(1992, 2, 2)).gender(Gender.FEMALE).build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        User recep = userRepository.findById(objectMapper.readTree(resp).get("id").asText()).orElseThrow();
        recep.setRole(UserRole.RECEPTIONIST);
        return userRepository.saveAndFlush(recep);
    }

    private ProfessionalProfile createOtherProfessional() throws Exception {
        String resp = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateUserDTO.builder()
                        .name("Other Doctor").email("queue.other@test.com").password("password1")
                        .cpf("31000002772").phone("11955555555")
                        .birthDate(LocalDate.of(1970, 4, 4)).gender(Gender.MALE).build())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        User user = userRepository.findById(objectMapper.readTree(resp).get("id").asText()).orElseThrow();
        user.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(user);
        return professionalProfileRepository.saveAndFlush(ProfessionalProfile.builder()
                .user(user).specialty(Specialty.NEUROLOGIA).licenseNumber("CRM-RJ-55555").build());
    }

    private void createAppointmentFor(ProfessionalProfile professional, AppointmentStatus status) {
        PatientProfile patient = patientProfileRepository.findById(patientProfileId).orElseThrow();
        appointmentRepository.saveAndFlush(Appointment.builder().patient(patient).professional(professional)
                .scheduledAt(LocalDateTime.now()).status(status).modality(AppointmentModality.IN_PERSON)
                .reason("Consulta").build());
    }

    @Test
    void testGetQueueReturnsTodaysCheckedInAppointments() throws Exception {
        createAppointment(AppointmentStatus.CHECKED_IN);
        createAppointment(AppointmentStatus.IN_PROGRESS);
        createAppointment(AppointmentStatus.CONFIRMED); // should NOT appear

        mockMvc.perform(get("/appointments/queue")
                .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].status",
                        containsInAnyOrder("CHECKED_IN", "IN_PROGRESS")));
    }

    @Test
    void testGetQueueEmptyWhenNoneCheckedIn() throws Exception {
        createAppointment(AppointmentStatus.CONFIRMED);

        mockMvc.perform(get("/appointments/queue")
                .header("Authorization", "Bearer " + professionalToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void testGetQueueAsAdmin() throws Exception {
        createAppointment(AppointmentStatus.CHECKED_IN);

        User profUser = userRepository.findById(professionalUserId).orElseThrow();
        profUser.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(profUser);
        String adminToken = loginToken("queue.doctor@test.com", "password1");

        mockMvc.perform(get("/appointments/queue")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Restore role
        profUser.setRole(UserRole.PROFESSIONAL);
        userRepository.saveAndFlush(profUser);
    }
}

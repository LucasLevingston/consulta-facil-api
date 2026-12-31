package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.api.dto.appointment.WalkInAppointmentResponseDTO;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("WalkInAppointmentService creation")
class WalkInAppointmentServiceCreationTest extends WalkInAppointmentServiceScenarioBase {

    @Nested
    @DisplayName("Patient Resolution Tests")
    class PatientResolutionTests {

        @Test
        @DisplayName("Should use existing patient when patientId provided")
        void patientResolution_existingPatientId_usesExisting() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getPatientId()).isEqualTo("patient-profile-1");
            assertThat(result.getPatientName()).isEqualTo("João da Silva");
        }

        @Test
        @DisplayName("Should find existing patient by CPF and use their profile")
        void patientResolution_existingPatientByCpf_usesExisting() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientNameAndCpf();
            // The account is linked only when CPF and birth date both match what is stored on it.
            dto.setPatientCpf("52998224725");
            dto.setPatientBirthDate(LocalDate.of(1990, 5, 20));

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(userRepository.findByCpf("52998224725")).thenReturn(Optional.of(existingPatient.getUser()));
            when(patientProfileRepository.findByUserId("patient-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getPatientId()).isEqualTo("patient-profile-1");
            assertThat(result.getPatientName()).isEqualTo("João da Silva");
        }

        @Test
        @DisplayName("Should create minimal patient when new patient info provided")
        void patientResolution_newPatient_createsMinimal() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientNameAndCpf();

            User newPatientUser = User.builder()
                    .id("new-patient-user-1")
                    .email("walkin-98765432100@saudefacil.local")
                    .name("Maria Santos")
                    .cpf("98765432100")
                    .phone("11988888888")
                    .password("x")
                    .role(UserRole.PATIENT)
                    .build();

            PatientProfile newPatient = new PatientProfile();
            newPatient.setId("new-patient-id");
            newPatient.setUser(newPatientUser);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(userRepository.findByCpf("98765432100")).thenReturn(Optional.empty());
            when(userRepository.save(any())).thenReturn(newPatientUser);
            when(patientProfileRepository.save(any())).thenReturn(newPatient);
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getPatientName()).isEqualTo("Maria Santos");

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            User savedUser = userCaptor.getValue();
            assertThat(savedUser.getName()).isEqualTo("Maria Santos");
            assertThat(savedUser.getCpf()).isNull();
            assertThat(savedUser.getWalkInCpf()).isEqualTo("98765432100");
            assertThat(savedUser.getEmail()).startsWith("walkin-").endsWith("@saudefacil.local");
        }
    }

    @Nested
    @DisplayName("Appointment Creation Tests")
    class AppointmentCreationTests {

        @Test
        @DisplayName("Should create appointment with COMPLETED status and WALK_IN source")
        void create_validRequest_setsCorrectStatus() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);
            verify(appointmentRepository).save(appointmentCaptor.capture());
            Appointment saved = appointmentCaptor.getValue();

            assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
            assertThat(saved.getSource()).isEqualTo(AppointmentSource.WALK_IN);
        }

        @Test
        @DisplayName("Should set appointment details from DTO")
        void create_validRequest_mapsAllDetails() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            dto.setReason("Dor de cabeça");
            dto.setNotes("Paciente com histórico de enxaqueca");
            dto.setDurationMinutes(45);
            dto.setPaymentStatus(AppointmentPaymentStatus.PAID);
            dto.setPaymentAmount(new java.math.BigDecimal("200.0"));

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));

            Appointment savedAppt = new Appointment();
            savedAppt.setId("appt-1");
            when(appointmentRepository.save(any())).thenReturn(savedAppt);

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);
            verify(appointmentRepository).save(appointmentCaptor.capture());
            Appointment saved = appointmentCaptor.getValue();

            assertThat(saved.getReason()).isEqualTo("Dor de cabeça");
            assertThat(saved.getNotes()).isEqualTo("Paciente com histórico de enxaqueca");
            assertThat(saved.getDurationMinutes()).isEqualTo(45);
            assertThat(saved.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
        }
    }
}

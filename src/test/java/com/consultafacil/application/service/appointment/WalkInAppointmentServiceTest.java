package com.consultafacil.application.service.appointment;

import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicReceptionist;
import java.util.List;
import com.consultafacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.consultafacil.api.dto.appointment.WalkInAppointmentResponseDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentPaymentStatus;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("WalkInAppointmentService Tests")
class WalkInAppointmentServiceTest extends WalkInAppointmentServiceScenarioBase {

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should reject future performedAt")
        void validate_futurePerformedAt_throwsIllegalArgument() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            dto.setPerformedAt(LocalDateTime.now().plusHours(1));

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("performedAt cannot be in the future");
        }

        @Test
        @DisplayName("Should reject missing patient info (no ID and no name+cpf)")
        void validate_missingPatientInfo_throwsIllegalArgument() {
            CreateWalkInAppointmentDTO dto = new CreateWalkInAppointmentDTO();
            dto.setProfessionalId("prof-profile-1");
            dto.setPerformedAt(LocalDateTime.now().minusHours(1));
            dto.setReason("Test");
            dto.setNotes("Test");
            dto.setPaymentStatus(AppointmentPaymentStatus.FREE);
            dto.setDurationMinutes(30);

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Either patientId or (patientName + patientCpf) is required");
        }

        @Test
        @DisplayName("Should reject payment amount missing when status is not FREE")
        void validate_missingPaymentAmount_throwsIllegalArgument() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            dto.setPaymentStatus(AppointmentPaymentStatus.PAID);
            dto.setPaymentAmount(null);

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("paymentAmount is required when paymentStatus is not FREE");
        }

    }

    @Nested
    @DisplayName("Authorization Tests")
    class AuthorizationTests {

        @Test
        @DisplayName("Should allow ADMIN to create walk-in appointment for any professional")
        void auth_adminUser_successfullyCreates() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));

            Appointment savedAppt = new Appointment();
            savedAppt.setId("appt-1");
            when(appointmentRepository.save(any())).thenReturn(savedAppt);

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("Should allow RECEPTIONIST to create walk-in appointment")
        void auth_receptionistUser_successfullyCreates() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("receptionist-1")).thenReturn(Optional.of(receptionistUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            when(clinicReceptionistRepository.findByUserId("receptionist-1")).thenReturn(List.of(
                    ClinicReceptionist.builder().clinic(Clinic.builder().id("clinic-1").build()).build()));
            when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-profile-1"))
                    .thenReturn(true);
            dto.setClinicId(null);

            WalkInAppointmentResponseDTO result = service.create("receptionist-1", dto);

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("Should allow PROFESSIONAL to create walk-in for themselves")
        void auth_professionalCreatingForSelf_succeeds() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("prof-1")).thenReturn(Optional.of(professionalUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(professionalProfileRepository.findByUserId("prof-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("prof-1", dto);

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("Should deny PROFESSIONAL creating walk-in for another professional")
        void auth_professionalCreatingForOther_denied() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            ProfessionalProfile otherProfessional = new ProfessionalProfile();
            otherProfessional.setId("other-prof-id");
            otherProfessional.setUser(User.builder().id("other-prof").role(UserRole.PROFESSIONAL).build());
            otherProfessional.setStatus(ProfessionalProfileStatus.ACTIVE);

            when(userRepository.findById("prof-1")).thenReturn(Optional.of(professionalUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(otherProfessional));
            when(professionalProfileRepository.findByUserId("prof-1")).thenReturn(Optional.of(professionalProfile));

            assertThatThrownBy(() -> service.create("prof-1", dto))
                    .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
                    .hasMessageContaining("Professional can only register walk-in appointments for themselves");
        }
    }
}

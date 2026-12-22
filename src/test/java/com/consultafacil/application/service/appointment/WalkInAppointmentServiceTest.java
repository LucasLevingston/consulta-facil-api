package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.consultafacil.api.dto.appointment.WalkInAppointmentResponseDTO;
import com.consultafacil.api.dto.appointment.WalkInClinicalNoteDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ClinicalNote;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentPaymentStatus;
import com.consultafacil.domain.enums.AppointmentSource;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WalkInAppointmentService Tests")
class WalkInAppointmentServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    ClinicalNoteRepositoryPort clinicalNoteRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    WalkInAppointmentService service;
    User adminUser;
    User receptionistUser;
    User professionalUser;
    ProfessionalProfile professionalProfile;
    PatientProfile existingPatient;

    @BeforeEach
    void setUp() {
        service = new WalkInAppointmentService(
                appointmentRepository,
                clinicalNoteRepository,
                userRepository,
                patientProfileRepository,
                professionalProfileRepository
        );

        adminUser = User.builder()
                .id("admin-1")
                .email("admin@email.com")
                .name("Admin User")
                .password("x")
                .role(UserRole.ADMIN)
                .build();

        receptionistUser = User.builder()
                .id("receptionist-1")
                .email("receptionist@email.com")
                .name("Receptionist")
                .password("x")
                .role(UserRole.RECEPTIONIST)
                .build();

        professionalUser = User.builder()
                .id("prof-1")
                .email("doctor@email.com")
                .name("Dr. Silva")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();

        professionalProfile = new ProfessionalProfile();
        professionalProfile.setId("prof-profile-1");
        professionalProfile.setUser(professionalUser);
        professionalProfile.setSpecialty(Specialty.CARDIOLOGIA);
        professionalProfile.setStatus(ProfessionalProfileStatus.ACTIVE);

        User existingPatientUser = User.builder()
                .id("patient-1")
                .email("patient@email.com")
                .name("João da Silva")
                .cpf("12345678901")
                .phone("11999999999")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        existingPatient = new PatientProfile();
        existingPatient.setId("patient-profile-1");
        existingPatient.setUser(existingPatientUser);
    }

    private CreateWalkInAppointmentDTO validRequestWithPatientId() {
        CreateWalkInAppointmentDTO dto = new CreateWalkInAppointmentDTO();
        dto.setPatientId("patient-profile-1");
        dto.setProfessionalId("prof-profile-1");
        dto.setPerformedAt(LocalDateTime.now().minusHours(1));
        dto.setReason("Consulta de rotina");
        dto.setNotes("Sem observações");
        dto.setPaymentStatus(AppointmentPaymentStatus.FREE);
        dto.setDurationMinutes(30);
        return dto;
    }

    private CreateWalkInAppointmentDTO validRequestWithPatientNameAndCpf() {
        CreateWalkInAppointmentDTO dto = new CreateWalkInAppointmentDTO();
        dto.setPatientName("Maria Santos");
        dto.setPatientCpf("98765432100");
        dto.setPatientPhone("11988888888");
        dto.setProfessionalId("prof-profile-1");
        dto.setPerformedAt(LocalDateTime.now().minusHours(1));
        dto.setReason("Urgência");
        dto.setNotes("Dor de cabeça");
        dto.setPaymentStatus(AppointmentPaymentStatus.FREE);
        dto.setDurationMinutes(30);
        return dto;
    }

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

        @Test
        @DisplayName("Should accept valid payment amount with PAID status")
        void validate_validPaymentAmount_succeeds() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            dto.setPaymentStatus(AppointmentPaymentStatus.PAID);
            dto.setPaymentAmount(new java.math.BigDecimal("150.0"));

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result).isNotNull();
            assertThat(result.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
            assertThat(result.getPaymentAmount()).isEqualTo(150.0);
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
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isNotNull();
        }

        @Test
        @DisplayName("Should allow RECEPTIONIST to create walk-in appointment")
        void auth_receptionistUser_successfullyCreates() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("receptionist-1")).thenReturn(Optional.of(receptionistUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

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

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(userRepository.findByCpf("98765432100")).thenReturn(Optional.of(existingPatient.getUser()));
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
                    .email("walkin-98765432100@consultafacil.local")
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
            assertThat(savedUser.getCpf()).isEqualTo("98765432100");
            assertThat(savedUser.getEmail()).contains("walkin-98765432100@consultafacil.local");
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
            dto.setPaymentMethod(com.consultafacil.domain.enums.WalkInPaymentMethod.CASH);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);
            verify(appointmentRepository).save(appointmentCaptor.capture());
            Appointment saved = appointmentCaptor.getValue();

            assertThat(saved.getReason()).isEqualTo("Dor de cabeça");
            assertThat(saved.getNotes()).isEqualTo("Paciente com histórico de enxaqueca");
            assertThat(saved.getDurationMinutes()).isEqualTo(45);
            assertThat(saved.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
            assertThat(saved.getPaymentAmount()).isEqualTo(200.0);
            assertThat(saved.getWalkInPaymentMethod()).isEqualTo("DINHEIRO");
        }
    }

    @Nested
    @DisplayName("Clinical Note Tests")
    class ClinicalNoteTests {

        @Test
        @DisplayName("Should create clinical note when provided in DTO")
        void clinicalNote_withNote_createsNote() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            WalkInClinicalNoteDTO clinicalNoteDto = new WalkInClinicalNoteDTO();
            clinicalNoteDto.setClinicalNotes("Paciente apresenta sintomas de gripe");
            clinicalNoteDto.setDiagnosis("Gripe");
            clinicalNoteDto.setDiagnosisCid("J11.1");
            clinicalNoteDto.setPrescription("Dipirona 500mg, 2x ao dia");
            clinicalNoteDto.setTreatmentPlan("Repouso e hidratação");
            clinicalNoteDto.setFollowUpInstructions("Retornar em 7 dias se sintomas persistirem");
            dto.setClinicalNote(clinicalNoteDto);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));

            Appointment savedAppointment = new Appointment();
            savedAppointment.setId("appt-1");
            when(appointmentRepository.save(any())).thenReturn(savedAppointment);

            ClinicalNote savedNote = new ClinicalNote();
            savedNote.setId("note-1");
            when(clinicalNoteRepository.save(any())).thenReturn(savedNote);

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getClinicalNoteId()).isEqualTo("note-1");

            ArgumentCaptor<ClinicalNote> noteCaptor = ArgumentCaptor.forClass(ClinicalNote.class);
            verify(clinicalNoteRepository).save(noteCaptor.capture());
            ClinicalNote created = noteCaptor.getValue();

            assertThat(created.getClinicalNotes()).isEqualTo("Paciente apresenta sintomas de gripe");
            assertThat(created.getDiagnosis()).isEqualTo("Gripe");
            assertThat(created.getDiagnosisCid()).isEqualTo("J11.1");
        }

        @Test
        @DisplayName("Should not create clinical note when not provided in DTO")
        void clinicalNote_withoutNote_skipsCreation() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.of(existingPatient));
            when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            WalkInAppointmentResponseDTO result = service.create("admin-1", dto);

            assertThat(result.getClinicalNoteId()).isNull();
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should throw ResourceNotFoundException when professional not found")
        void error_professionalNotFound_throwsNotFound() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(com.consultafacil.core.exception.ResourceNotFoundException.class)
                    .hasMessageContaining("ProfessionalProfile")
                    .hasMessageContaining("prof-profile-1");
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when professional is not active")
        void error_professionalNotActive_throwsIllegalArgument() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();
            professionalProfile.setStatus(ProfessionalProfileStatus.REJECTED);

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Professional is not active");
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when patient not found by ID")
        void error_patientNotFoundById_throwsNotFound() {
            CreateWalkInAppointmentDTO dto = validRequestWithPatientId();

            when(userRepository.findById("admin-1")).thenReturn(Optional.of(adminUser));
            when(professionalProfileRepository.findById("prof-profile-1")).thenReturn(Optional.of(professionalProfile));
            when(patientProfileRepository.findById("patient-profile-1")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create("admin-1", dto))
                    .isInstanceOf(com.consultafacil.core.exception.ResourceNotFoundException.class)
                    .hasMessageContaining("PatientProfile");
        }
    }
}

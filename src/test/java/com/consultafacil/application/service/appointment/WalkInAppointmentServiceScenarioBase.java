package com.consultafacil.application.service.appointment;

import java.time.Clock;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentPaymentStatus;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

@ExtendWith(MockitoExtension.class)
abstract class WalkInAppointmentServiceScenarioBase {


    @Mock
    protected AppointmentRepositoryPort appointmentRepository;

    @Mock
    protected ClinicalNoteRepositoryPort clinicalNoteRepository;

    @Mock
    protected UserRepositoryPort userRepository;

    @Mock
    protected PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    protected ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    protected ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    @Mock
    protected ClinicMemberRepositoryPort clinicMemberRepository;

    protected WalkInAppointmentService service;
    protected User adminUser;
    protected User receptionistUser;
    protected User professionalUser;
    protected ProfessionalProfile professionalProfile;
    protected PatientProfile existingPatient;

    @BeforeEach
    void setUp() {
        service = new WalkInAppointmentService(
                appointmentRepository,
                clinicalNoteRepository,
                userRepository,
                patientProfileRepository,
                professionalProfileRepository,
                Clock.systemDefaultZone(),
                clinicReceptionistRepository,
                clinicMemberRepository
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

    protected CreateWalkInAppointmentDTO validRequestWithPatientId() {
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

    protected CreateWalkInAppointmentDTO validRequestWithPatientNameAndCpf() {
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
}

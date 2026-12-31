package com.saudefacil.application.service.appointment;

import java.time.Clock;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ClinicalNote;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentSource;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.enums.WalkInPaymentMethod;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
abstract class WalkInAppointmentServiceTestBase {

    protected static final String PATIENT_CPF = "52998224725";
    protected static final LocalDate PATIENT_BIRTH_DATE = LocalDate.of(1990, 5, 20);

    @Mock protected AppointmentRepositoryPort appointmentRepository;
    @Mock protected ClinicalNoteRepositoryPort clinicalNoteRepository;
    @Mock protected UserRepositoryPort userRepository;
    @Mock protected PatientProfileRepositoryPort patientProfileRepository;
    @Mock protected ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock protected ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    @Mock protected ClinicMemberRepositoryPort clinicMemberRepository;
    @Mock protected ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;

    protected WalkInAppointmentService service;

    protected User professionalUser;
    protected ProfessionalProfile professional;
    protected User patientUser;
    protected PatientProfile patient;
    protected Appointment savedAppointment;

    @BeforeEach
    void baseSetUp() {
        service = new WalkInAppointmentService(appointmentRepository, clinicalNoteRepository, userRepository,
                patientProfileRepository, professionalProfileRepository, Clock.systemDefaultZone(),
                clinicReceptionistRepository, clinicMemberRepository, appointmentLimitGuard);
        professionalUser = User.builder().id("pro-1").name("Dr. Ana").email("ana@clinic.com")
                .role(UserRole.PROFESSIONAL).build();
        professional = ProfessionalProfile.builder().id("prof-1").user(professionalUser)
                .status(ProfessionalProfileStatus.ACTIVE).build();

        patientUser = User.builder().id("pat-1").name("João Silva").email("joao@email.com")
                .cpf(PATIENT_CPF).birthDate(PATIENT_BIRTH_DATE).role(UserRole.PATIENT).build();
        patient = PatientProfile.builder().id("patprof-1").user(patientUser).build();

        savedAppointment = Appointment.builder()
                .id("appt-1").patient(patient).professional(professional)
                .scheduledAt(LocalDateTime.now().minusHours(1))
                .status(AppointmentStatus.COMPLETED)
                .source(AppointmentSource.WALK_IN)
                .paymentStatus(AppointmentPaymentStatus.PAID)
                .paymentAmount(new BigDecimal("250.00"))
                .walkInPaymentMethod(WalkInPaymentMethod.PIX)
                .build();

        when(appointmentRepository.save(any())).thenReturn(savedAppointment);
        when(clinicalNoteRepository.save(any())).thenAnswer(inv -> {
            ClinicalNote n = inv.getArgument(0);
            return ClinicalNote.builder().id("note-1").appointment(n.getAppointment())
                    .clinicalNotes(n.getClinicalNotes()).diagnosis(n.getDiagnosis()).build();
        });
    }

    protected CreateWalkInAppointmentDTO buildDTO(String patientId, String patientName, String patientCpf) {
        CreateWalkInAppointmentDTO dto = new CreateWalkInAppointmentDTO();
        dto.setPatientId(patientId);
        dto.setPatientName(patientName);
        dto.setPatientCpf(patientCpf);
        dto.setPatientBirthDate(PATIENT_BIRTH_DATE);
        dto.setProfessionalId("prof-1");
        dto.setPerformedAt(LocalDateTime.now().minusHours(1));
        dto.setPaymentStatus(AppointmentPaymentStatus.PAID);
        dto.setPaymentAmount(new BigDecimal("250.00"));
        dto.setPaymentMethod(WalkInPaymentMethod.PIX);
        return dto;
    }
}

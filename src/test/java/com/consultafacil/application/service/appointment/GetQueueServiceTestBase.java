package com.consultafacil.application.service.appointment;

import java.time.Clock;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
abstract class GetQueueServiceTestBase {

    @Mock
    protected AppointmentRepositoryPort appointmentRepository;

    @Mock
    protected ProfessionalProfileRepositoryPort professionalProfileRepository;

    protected GetQueueService service;
    protected LocalDateTime now;
    protected User patientUser;
    protected User professionalUser;
    protected PatientProfile patient;
    protected ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        service = new GetQueueService(appointmentRepository, professionalProfileRepository, Clock.systemDefaultZone());

        now = LocalDateTime.now();

        patientUser = User.builder()
                .id("patient-user-1")
                .email("patient@example.com")
                .name("John Patient")
                .build();

        professionalUser = User.builder()
                .id("professional-user-1")
                .email("prof@example.com")
                .name("Dr. Jane Professional")
                .build();

        patient = PatientProfile.builder()
                .id("patient-1")
                .user(patientUser)
                .build();

        professional = ProfessionalProfile.builder()
                .id("professional-1")
                .user(professionalUser)
                .specialty(Specialty.CARDIOLOGIA)
                .build();
    }
}

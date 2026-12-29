package com.saudefacil.application.service.prescription;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.Prescription;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DownloadPrescriptionServiceTest {

    @Mock PrescriptionRepositoryPort prescriptionRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock StoragePort storagePort;
    @Spy OwnershipValidator ownershipValidator = new OwnershipValidator();

    @InjectMocks DownloadPrescriptionService service;

    Prescription prescription;

    @BeforeEach
    void setUp() {
        User patientUser = User.builder().id("u-patient").name("João").role(UserRole.PATIENT).build();
        User professionalUser = User.builder().id("u-prof").name("Dr. Ana").role(UserRole.PROFESSIONAL).build();

        PatientProfile patient = PatientProfile.builder().id("pat-1").user(patientUser).build();
        ProfessionalProfile professional = ProfessionalProfile.builder().id("prof-1").user(professionalUser).build();
        Appointment appointment = Appointment.builder().id("appt-1").patient(patient).professional(professional).build();

        prescription = Prescription.builder()
                .id("rx-1")
                .appointment(appointment)
                .patient(patient)
                .professional(professional)
                .pdfUrl("https://s3.example.com/rx.pdf")
                .build();

        when(prescriptionRepository.findById("rx-1")).thenReturn(Optional.of(prescription));
        when(storagePort.resolveUrl(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void download_ownerPatient_returnsPdfUrl() {
        String url = service.execute("u-patient", "rx-1");

        assertThat(url).isEqualTo("https://s3.example.com/rx.pdf");
    }

    @Test
    void download_issuingProfessional_returnsPdfUrl() {
        String url = service.execute("u-prof", "rx-1");

        assertThat(url).isEqualTo("https://s3.example.com/rx.pdf");
    }

    @Test
    void download_admin_returnsPdfUrl() {
        User admin = User.builder().id("u-admin").name("Admin").role(UserRole.ADMIN).build();
        when(userRepository.findById("u-admin")).thenReturn(Optional.of(admin));

        String url = service.execute("u-admin", "rx-1");

        assertThat(url).isEqualTo("https://s3.example.com/rx.pdf");
    }

    @Test
    void download_otherPatient_denied() {
        assertThatThrownBy(() -> service.execute("u-other-patient", "rx-1"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void download_otherProfessional_denied() {
        assertThatThrownBy(() -> service.execute("u-other-prof", "rx-1"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void download_notFound_throwsResourceNotFoundException() {
        when(prescriptionRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("u-patient", "missing"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void download_prescriptionOfArchivedAppointment_throwsNotFound() {
        prescription.getAppointment().archive(java.time.LocalDateTime.now());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.execute("u-patient", "rx-1"))
                .isInstanceOf(com.saudefacil.core.exception.ResourceNotFoundException.class);
    }
}

package com.consultafacil.application.service.prescription;

import com.consultafacil.api.dto.prescription.PrescriptionDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.Prescription;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import com.consultafacil.domain.port.out.StoragePort;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ListAppointmentPrescriptionsServiceTest {

    @Mock PrescriptionRepositoryPort prescriptionRepository;
    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock StoragePort storagePort;
    @Spy OwnershipValidator ownershipValidator = new OwnershipValidator();

    @InjectMocks ListAppointmentPrescriptionsService service;

    Appointment appointment;
    Prescription prescription;

    @BeforeEach
    void setUp() {
        User profUser = User.builder().id("u-prof").name("Dr. Ana").role(UserRole.PROFESSIONAL).build();
        User patUser = User.builder().id("u-patient").name("João").role(UserRole.PATIENT).build();
        ProfessionalProfile professional = ProfessionalProfile.builder().id("prof-1").user(profUser).build();
        PatientProfile patient = PatientProfile.builder().id("pat-1").user(patUser).build();

        appointment = Appointment.builder().id("appt-1").patient(patient).professional(professional).build();
        prescription = Prescription.builder()
                .id("rx-1")
                .appointment(appointment)
                .professional(professional)
                .patient(patient)
                .medications("Ibuprofeno 400mg")
                .build();

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
    }

    @Test
    void list_ownerPatient_returnsMappedDTOs() {
        when(prescriptionRepository.findByAppointmentIdOrderByCreatedAtDesc("appt-1")).thenReturn(List.of(prescription));

        List<PrescriptionDTO> result = service.execute("u-patient", "appt-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).medications()).isEqualTo("Ibuprofeno 400mg");
        assertThat(result.get(0).professionalName()).isEqualTo("Dr. Ana");
    }

    @Test
    void list_issuingProfessional_returnsMappedDTOs() {
        when(prescriptionRepository.findByAppointmentIdOrderByCreatedAtDesc("appt-1")).thenReturn(List.of(prescription));

        List<PrescriptionDTO> result = service.execute("u-prof", "appt-1");

        assertThat(result).hasSize(1);
    }

    @Test
    void list_admin_returnsMappedDTOs() {
        User admin = User.builder().id("u-admin").name("Admin").role(UserRole.ADMIN).build();
        when(userRepository.findById("u-admin")).thenReturn(Optional.of(admin));
        when(prescriptionRepository.findByAppointmentIdOrderByCreatedAtDesc("appt-1")).thenReturn(List.of(prescription));

        List<PrescriptionDTO> result = service.execute("u-admin", "appt-1");

        assertThat(result).hasSize(1);
    }

    @Test
    void list_otherPatient_deniedAndNothingListed() {
        assertThatThrownBy(() -> service.execute("u-other-patient", "appt-1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(prescriptionRepository, never()).findByAppointmentIdOrderByCreatedAtDesc(anyString());
    }

    @Test
    void list_otherProfessional_denied() {
        assertThatThrownBy(() -> service.execute("u-other-prof", "appt-1"))
                .isInstanceOf(AccessDeniedException.class);

        verify(prescriptionRepository, never()).findByAppointmentIdOrderByCreatedAtDesc(anyString());
    }

    @Test
    void list_appointmentNotFound_throwsResourceNotFoundException() {
        when(appointmentRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("u-patient", "missing"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void list_noResults_returnsEmptyList() {
        when(prescriptionRepository.findByAppointmentIdOrderByCreatedAtDesc("appt-1")).thenReturn(List.of());

        List<PrescriptionDTO> result = service.execute("u-patient", "appt-1");

        assertThat(result).isEmpty();
    }
}

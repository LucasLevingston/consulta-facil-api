package com.saudefacil.application.service.appointment;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A malformed CPF is refused before any lookup, and a walk-in record by id needs its own CPF. */
class WalkInAppointmentServiceCpfTest extends WalkInAppointmentServiceTestBase {

    private static final String NOT_CONFIRMED = "Não foi possível confirmar a identidade do paciente com os dados informados";
    private static final String FORMATTED_PATIENT_CPF = "529.982.247-25";
    private static final String OTHER_VALID_CPF = "111.444.777-35";

    @BeforeEach
    void setUpStaff() {
        User admin = User.builder().id("adm-1").role(UserRole.ADMIN).build();
        when(userRepository.findById("adm-1")).thenReturn(Optional.of(admin));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
    }

    @Test
    void invalidCheckDigits_withNameAndCpf_isRejectedBeforeAnyLookup() {
        assertThatThrownBy(() -> service.create("adm-1", buildDTO(null, "Pessoa", "123.456.789-00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("patientCpf is not a valid CPF");

        verify(userRepository, never()).findById("adm-1");
        verify(userRepository, never()).findByCpf(any());
        verify(userRepository, never()).findWalkInRecordByCpf(any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void invalidCheckDigits_withPatientId_isRejectedBeforePatientLookup() {
        assertThatThrownBy(() -> service.create("adm-1", buildDTO("walkprof-1", null, "12345678901")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("patientCpf is not a valid CPF");

        verify(patientProfileRepository, never()).findById(any());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void walkInRecordById_withMatchingWalkInCpf_recordsAppointmentWithoutLinking() {
        PatientProfile walkInProfile = walkInRecordProfile();
        when(patientProfileRepository.findById("walkprof-1")).thenReturn(Optional.of(walkInProfile));

        service.create("adm-1", buildDTO("walkprof-1", null, FORMATTED_PATIENT_CPF));

        ArgumentCaptor<Appointment> saved = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(saved.capture());
        assertThat(saved.getValue().getPatient()).isSameAs(walkInProfile);
        assertThat(saved.getValue().getIdentityVerifiedBy()).isNull();
        assertThat(saved.getValue().getIdentityVerifiedAt()).isNull();
    }

    @Test
    void walkInRecordById_withAnotherCpf_isRejectedWithoutSaving() {
        when(patientProfileRepository.findById("walkprof-1")).thenReturn(Optional.of(walkInRecordProfile()));

        assertThatThrownBy(() -> service.create("adm-1", buildDTO("walkprof-1", null, OTHER_VALID_CPF)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(NOT_CONFIRMED);

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void walkInRecordById_withoutCpf_isRejectedWithoutSaving() {
        when(patientProfileRepository.findById("walkprof-1")).thenReturn(Optional.of(walkInRecordProfile()));

        assertThatThrownBy(() -> service.create("adm-1", buildDTO("walkprof-1", null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(NOT_CONFIRMED);

        verify(appointmentRepository, never()).save(any());
    }

    private PatientProfile walkInRecordProfile() {
        User walkInUser = User.builder().id("walk-1").name("Pessoa Digitada")
                .email("walkin-abc@saudefacil.local").walkInCpf(PATIENT_CPF)
                .role(UserRole.PATIENT).build();
        return PatientProfile.builder().id("walkprof-1").user(walkInUser).build();
    }
}

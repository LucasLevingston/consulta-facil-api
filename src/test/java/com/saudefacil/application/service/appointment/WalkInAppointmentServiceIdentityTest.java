package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WalkInAppointmentServiceIdentityTest extends WalkInAppointmentServiceTestBase {

    private static final String NOT_CONFIRMED = "Não foi possível confirmar a identidade do paciente com os dados informados";
    private static final String PATIENT_CPF_FORMATTED = "123.456.789-01";
    private static final LocalDate WRONG_BIRTH_DATE = LocalDate.of(1991, 1, 1);

    @BeforeEach
    void setUpReceptionStaff() {
        User admin = User.builder().id("adm-1").role(UserRole.ADMIN).build();
        when(userRepository.findById("adm-1")).thenReturn(Optional.of(admin));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
    }

    @Test
    void patientId_wrongBirthDate_rejectsWithoutSaving() {
        when(patientProfileRepository.findById("patprof-1")).thenReturn(Optional.of(patient));
        CreateWalkInAppointmentDTO dto = buildDTO("patprof-1", null, PATIENT_CPF_FORMATTED);
        dto.setPatientBirthDate(WRONG_BIRTH_DATE);

        assertThatThrownBy(() -> service.create("adm-1", dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(NOT_CONFIRMED);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void patientId_missingCpf_rejectsWithTheSameMessage() {
        when(patientProfileRepository.findById("patprof-1")).thenReturn(Optional.of(patient));
        CreateWalkInAppointmentDTO dto = buildDTO("patprof-1", null, null);

        assertThatThrownBy(() -> service.create("adm-1", dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(NOT_CONFIRMED);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void nameAndCpf_matchingIdentity_linksAndRecordsWhoAndWhen() {
        when(userRepository.findByCpf(PATIENT_CPF)).thenReturn(Optional.of(patientUser));
        when(patientProfileRepository.findByUserId("pat-1")).thenReturn(Optional.of(patient));

        service.create("adm-1", buildDTO(null, "Outro Nome", PATIENT_CPF_FORMATTED));

        ArgumentCaptor<Appointment> saved = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(saved.capture());
        assertThat(saved.getValue().getPatient()).isSameAs(patient);
        assertThat(saved.getValue().getIdentityVerifiedBy()).isEqualTo("adm-1");
        assertThat(saved.getValue().getIdentityVerifiedAt()).isNotNull();
    }

    @Test
    void nameAndCpf_wrongBirthDate_usesWalkInRecordAndDoesNotLink() {
        when(userRepository.findByCpf(PATIENT_CPF)).thenReturn(Optional.of(patientUser));
        when(userRepository.findWalkInRecordByCpf(PATIENT_CPF)).thenReturn(Optional.empty());
        when(userRepository.save(any())).thenReturn(patientUser);
        when(patientProfileRepository.save(any())).thenReturn(patient);
        CreateWalkInAppointmentDTO dto = buildDTO(null, "Pessoa Digitada", PATIENT_CPF_FORMATTED);
        dto.setPatientBirthDate(WRONG_BIRTH_DATE);

        service.create("adm-1", dto);

        verify(userRepository).save(any());
        ArgumentCaptor<Appointment> saved = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(saved.capture());
        assertThat(saved.getValue().getIdentityVerifiedBy()).isNull();
        assertThat(saved.getValue().getIdentityVerifiedAt()).isNull();
    }

    @Test
    void nameAndCpf_accountWithoutStoredBirthDate_usesWalkInRecord() {
        User noBirthDate = User.builder().id("pat-2").name("Sem Nascimento").email("sem@email.com")
                .cpf(PATIENT_CPF).role(UserRole.PATIENT).build();
        when(userRepository.findByCpf(PATIENT_CPF)).thenReturn(Optional.of(noBirthDate));
        when(userRepository.findWalkInRecordByCpf(PATIENT_CPF)).thenReturn(Optional.empty());
        when(userRepository.save(any())).thenReturn(patientUser);
        when(patientProfileRepository.save(any())).thenReturn(patient);

        service.create("adm-1", buildDTO(null, "Pessoa", PATIENT_CPF_FORMATTED));

        verify(userRepository).save(any());
        verify(patientProfileRepository, never()).findByUserId("pat-2");
    }
}

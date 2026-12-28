package com.consultafacil.application.service.appointment;

import java.time.Clock;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckInByStaffServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ClinicReceptionistRepositoryPort receptionistRepository;
    @Mock ProfessionalProfileRepositoryPort professionalRepository;
    ListAwaitingCheckInService list;
    CheckInByStaffService service;

    Appointment appointment;

    @BeforeEach
    void setUp() {
        list = new ListAwaitingCheckInService(appointmentRepository, receptionistRepository, professionalRepository,
                Clock.systemDefaultZone());
        service = new CheckInByStaffService(list, appointmentRepository, Clock.systemDefaultZone());
        User user = User.builder().id("u-1").name("Paciente Fictício").build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(user);
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(user);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setScheduledAt(LocalDateTime.now());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
    }

    private void receptionistOfClinicWith(List<Appointment> appointments) {
        Clinic clinic = new Clinic();
        clinic.setId("c-1");
        when(receptionistRepository.findByUserId("rec"))
                .thenReturn(List.of(ClinicReceptionist.builder().id("r-1").clinic(clinic).build()));
        when(appointmentRepository.findClinicQueueAppointments(eq("c-1"), anyList(), any(), any()))
                .thenReturn(appointments);
    }

    @Test
    void queuesAnAppointmentOfTheReceptionistsClinic() {
        receptionistOfClinicWith(List.of(appointment));
        when(appointmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        when(appointmentRepository.findById("appt-1")).thenReturn(java.util.Optional.of(appointment));

        var result = service.execute("appt-1", "rec", "ROLE_RECEPTIONIST");

        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    void refusesAnAppointmentFromAnotherClinic() {
        receptionistOfClinicWith(List.of());

        assertThatThrownBy(() -> service.execute("appt-1", "rec", "ROLE_RECEPTIONIST"))
                .isInstanceOf(BadRequestException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void listsNothingForAnUnknownRole() {
        assertThat(list.execute("u-1", "ROLE_PATIENT")).isEmpty();
    }
}

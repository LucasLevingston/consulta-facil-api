package com.saudefacil.application.service.appointment;

import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProcedureRequest;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.ProcedureRequestStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpireUnpaidOnlineAppointmentsServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 30, 10, 0);

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock AppointmentNotificationPort appointmentNotification;
    @Mock ProcedureRequestRepositoryPort procedureRequestRepository;
    @Mock BusinessMetrics businessMetrics;

    @InjectMocks ExpireUnpaidOnlineAppointmentsService service;

    private Appointment pending(String id, LocalDateTime scheduledAt) {
        return Appointment.builder()
                .id(id)
                .status(AppointmentStatus.PENDING)
                .paymentStatus(AppointmentPaymentStatus.PENDING_PAYMENT)
                .paymentPreferenceId("pref-" + id)
                .scheduledAt(scheduledAt)
                .build();
    }

    @Test
    void execute_queriesOpenOnlinePaymentsBeforeTheWindowAndTheStart() {
        when(appointmentRepository.findUnpaidOnlineAppointmentsDue(any(), any())).thenReturn(List.of());

        int cancelled = service.execute(NOW);

        assertThat(cancelled).isZero();
        verify(appointmentRepository).findUnpaidOnlineAppointmentsDue(NOW.minusHours(24), NOW);
        verifyNoInteractions(appointmentNotification, businessMetrics);
    }

    @Test
    void execute_createdMoreThan24hAgo_cancelsWithPaymentWindowReason() {
        Appointment appointment = pending("a-1", NOW.plusDays(2));
        when(appointmentRepository.findUnpaidOnlineAppointmentsDue(any(), any())).thenReturn(List.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);
        when(procedureRequestRepository.findByAppointmentId("a-1")).thenReturn(Optional.empty());

        int cancelled = service.execute(NOW);

        assertThat(cancelled).isEqualTo(1);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELED);
        assertThat(appointment.getCancellationReason()).isEqualTo(ExpireUnpaidOnlineAppointmentsService.REASON_PAYMENT_WINDOW);
        assertThat(appointment.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PENDING_PAYMENT);
        verify(appointmentNotification).notifyCanceled(appointment);
        verify(businessMetrics).recordAppointmentCanceled();
    }

    @Test
    void execute_startTimePassed_cancelsWithStartPassedReason() {
        Appointment appointment = pending("a-2", NOW.minusHours(1));
        when(appointmentRepository.findUnpaidOnlineAppointmentsDue(any(), any())).thenReturn(List.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);
        when(procedureRequestRepository.findByAppointmentId("a-2")).thenReturn(Optional.empty());

        service.execute(NOW);

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELED);
        assertThat(appointment.getCancellationReason()).isEqualTo(ExpireUnpaidOnlineAppointmentsService.REASON_START_PASSED);
    }

    @Test
    void execute_scheduledProcedureRequest_isReturnedToPending() {
        Appointment appointment = pending("a-3", NOW.plusDays(1));
        ProcedureRequest request = new ProcedureRequest();
        request.setStatus(ProcedureRequestStatus.SCHEDULED);
        request.setAppointment(appointment);
        when(appointmentRepository.findUnpaidOnlineAppointmentsDue(any(), any())).thenReturn(List.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);
        when(procedureRequestRepository.findByAppointmentId("a-3")).thenReturn(Optional.of(request));

        service.execute(NOW);

        ArgumentCaptor<ProcedureRequest> captor = ArgumentCaptor.forClass(ProcedureRequest.class);
        verify(procedureRequestRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ProcedureRequestStatus.PENDING);
        assertThat(captor.getValue().getAppointment()).isNull();
    }

    @Test
    void execute_procedureRequestNotScheduled_isLeftAlone() {
        Appointment appointment = pending("a-4", NOW.plusDays(1));
        ProcedureRequest request = new ProcedureRequest();
        request.setStatus(ProcedureRequestStatus.PENDING);
        when(appointmentRepository.findUnpaidOnlineAppointmentsDue(any(), any())).thenReturn(List.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);
        when(procedureRequestRepository.findByAppointmentId("a-4")).thenReturn(Optional.of(request));

        service.execute(NOW);

        verify(procedureRequestRepository, never()).save(any());
    }
}

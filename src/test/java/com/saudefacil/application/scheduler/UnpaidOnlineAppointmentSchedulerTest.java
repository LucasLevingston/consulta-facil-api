package com.saudefacil.application.scheduler;

import com.saudefacil.application.service.appointment.ExpireUnpaidOnlineAppointmentsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnpaidOnlineAppointmentSchedulerTest {

    /** 2026-12-30 09:00 in Fortaleza. */
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneId.of("America/Fortaleza"));

    @Mock ExpireUnpaidOnlineAppointmentsService expireService;

    private UnpaidOnlineAppointmentScheduler scheduler;

    @Test
    void expireUnpaidOnlineAppointments_runsWithTheBusinessClock() {
        when(expireService.execute(any())).thenReturn(0);
        scheduler = new UnpaidOnlineAppointmentScheduler(expireService, CLOCK);

        scheduler.expireUnpaidOnlineAppointments();

        verify(expireService).execute(LocalDateTime.of(2026, 12, 30, 9, 0));
    }

    @Test
    void expireUnpaidOnlineAppointments_serviceFails_doesNotPropagate() {
        when(expireService.execute(any())).thenThrow(new IllegalStateException("db down"));
        scheduler = new UnpaidOnlineAppointmentScheduler(expireService, CLOCK);

        scheduler.expireUnpaidOnlineAppointments();
    }
}

package com.saudefacil.application.consumer;

import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.event.AppointmentRescheduledEvent;
import com.saudefacil.domain.port.out.EmailPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AppointmentRescheduledEmailTest {

    @Mock
    EmailPort emailPort;

    @InjectMocks
    AppointmentEmailConsumer consumer;

    private AppointmentRescheduledEvent event(boolean emailEnabled) {
        return new AppointmentRescheduledEvent("evt-4", "appt-1", "p-1",
                "João", "joao@email.com", "+5511999990000",
                "prof-1", "Dra. Ana", "ana@email.com", "+5511888880000",
                LocalDateTime.of(2027, 1, 2, 9, 30), AppointmentModality.IN_PERSON, emailEnabled,
                "2026-12-30T10:00:00Z");
    }

    @Test
    void onAppointmentRescheduled_sendsTheNoticeWithTheNewDate() {
        consumer.onAppointmentRescheduled(event(true));

        verify(emailPort).sendAppointmentRescheduled(
                "joao@email.com", "João", "Dra. Ana", "02/01/2027 às 09:30");
    }

    @Test
    void onAppointmentRescheduled_patientOptedOut_sendsNothing() {
        consumer.onAppointmentRescheduled(event(false));

        verify(emailPort, never()).sendAppointmentRescheduled(any(), any(), any(), any());
    }

    @Test
    void onAppointmentRescheduled_emailPortThrows_doesNotPropagate() {
        doThrow(new RuntimeException("SES error")).when(emailPort)
                .sendAppointmentRescheduled(any(), any(), any(), any());

        consumer.onAppointmentRescheduled(event(true));
    }
}

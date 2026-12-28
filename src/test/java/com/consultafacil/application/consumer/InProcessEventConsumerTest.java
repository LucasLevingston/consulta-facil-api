package com.consultafacil.application.consumer;

import com.consultafacil.domain.event.AppointmentCanceledEvent;
import com.consultafacil.domain.event.AppointmentConfirmedEvent;
import com.consultafacil.domain.event.AppointmentCreatedEvent;
import com.consultafacil.domain.event.PaymentFailedEvent;
import com.consultafacil.domain.event.PaymentSucceededEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class InProcessEventConsumerTest {

    @Mock AppointmentEmailConsumer appointmentEmailConsumer;
    @Mock AppointmentWhatsAppConsumer appointmentWhatsAppConsumer;
    @Mock PaymentEmailConsumer paymentEmailConsumer;

    @InjectMocks InProcessEventConsumer consumer;

    @Test
    void appointmentEvents_reachEmailAndWhatsApp() {
        AppointmentCreatedEvent created = mock(AppointmentCreatedEvent.class);
        AppointmentCanceledEvent canceled = mock(AppointmentCanceledEvent.class);
        AppointmentConfirmedEvent confirmed = mock(AppointmentConfirmedEvent.class);

        consumer.email(created);
        consumer.whatsApp(created);
        consumer.email(canceled);
        consumer.whatsApp(canceled);
        consumer.email(confirmed);
        consumer.whatsApp(confirmed);

        verify(appointmentEmailConsumer).onAppointmentCreated(created);
        verify(appointmentWhatsAppConsumer).onAppointmentCreated(created);
        verify(appointmentEmailConsumer).onAppointmentCanceled(canceled);
        verify(appointmentWhatsAppConsumer).onAppointmentCanceled(canceled);
        verify(appointmentEmailConsumer).onAppointmentConfirmed(confirmed);
        verify(appointmentWhatsAppConsumer).onAppointmentConfirmed(confirmed);
    }

    @Test
    void everyListenerWaitsForCommitAndAlsoRunsWithoutATransaction() {
        var listeners = java.util.Arrays.stream(InProcessEventConsumer.class.getDeclaredMethods())
                .filter(m -> !m.isSynthetic())
                .map(m -> m.getAnnotation(org.springframework.transaction.event.TransactionalEventListener.class))
                .toList();

        org.assertj.core.api.Assertions.assertThat(listeners).hasSize(8).allSatisfy(listener -> {
            org.assertj.core.api.Assertions.assertThat(listener).isNotNull();
            org.assertj.core.api.Assertions.assertThat(listener.fallbackExecution()).isTrue();
        });
    }

    @Test
    void paymentEvents_reachEmail() {
        PaymentSucceededEvent succeeded = mock(PaymentSucceededEvent.class);
        PaymentFailedEvent failed = mock(PaymentFailedEvent.class);

        consumer.email(succeeded);
        consumer.email(failed);

        verify(paymentEmailConsumer).onPaymentSucceeded(succeeded);
        verify(paymentEmailConsumer).onPaymentFailed(failed);
    }
}

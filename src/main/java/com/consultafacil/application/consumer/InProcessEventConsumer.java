package com.consultafacil.application.consumer;

import com.consultafacil.domain.event.AppointmentCanceledEvent;
import com.consultafacil.domain.event.AppointmentConfirmedEvent;
import com.consultafacil.domain.event.AppointmentCreatedEvent;
import com.consultafacil.domain.event.PaymentFailedEvent;
import com.consultafacil.domain.event.PaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Delivery without a broker: {@code EventPublisher} raises Spring events only when RabbitMQ cannot take them.
 * Delivery waits for the publishing transaction to commit (immediate without one) and runs off the request thread; Spring logs any exception thrown by an async listener.
 */
@Component
@RequiredArgsConstructor
public class InProcessEventConsumer {

    private final AppointmentEmailConsumer appointmentEmailConsumer;
    private final AppointmentWhatsAppConsumer appointmentWhatsAppConsumer;
    private final PaymentEmailConsumer paymentEmailConsumer;

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void email(AppointmentCreatedEvent event) {
        appointmentEmailConsumer.onAppointmentCreated(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void whatsApp(AppointmentCreatedEvent event) {
        appointmentWhatsAppConsumer.onAppointmentCreated(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void email(AppointmentCanceledEvent event) {
        appointmentEmailConsumer.onAppointmentCanceled(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void whatsApp(AppointmentCanceledEvent event) {
        appointmentWhatsAppConsumer.onAppointmentCanceled(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void email(AppointmentConfirmedEvent event) {
        appointmentEmailConsumer.onAppointmentConfirmed(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void whatsApp(AppointmentConfirmedEvent event) {
        appointmentWhatsAppConsumer.onAppointmentConfirmed(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void email(PaymentSucceededEvent event) {
        paymentEmailConsumer.onPaymentSucceeded(event);
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void email(PaymentFailedEvent event) {
        paymentEmailConsumer.onPaymentFailed(event);
    }
}

package com.saudefacil.core.messaging;

import com.saudefacil.domain.event.AppointmentCanceledEvent;
import com.saudefacil.domain.event.AppointmentConfirmedEvent;
import com.saudefacil.domain.event.AppointmentCreatedEvent;
import com.saudefacil.domain.event.AppointmentRescheduledEvent;
import com.saudefacil.domain.event.PaymentFailedEvent;
import com.saudefacil.domain.event.PaymentSucceededEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ApplicationEventPublisher localEvents;

    public EventPublisher(@Autowired(required = false) RabbitTemplate rabbitTemplate,
                          ApplicationEventPublisher localEvents) {
        this.rabbitTemplate = rabbitTemplate;
        this.localEvents = localEvents;
    }

    public void publishAppointmentCreated(AppointmentCreatedEvent event) {
        publish(RabbitMQConstants.RK_APPOINTMENTS_CREATED, event);
    }

    public void publishAppointmentCanceled(AppointmentCanceledEvent event) {
        publish(RabbitMQConstants.RK_APPOINTMENTS_CANCELED, event);
    }

    public void publishAppointmentRescheduled(AppointmentRescheduledEvent event) {
        publish(RabbitMQConstants.RK_APPOINTMENTS_RESCHEDULED, event);
    }

    public void publishAppointmentConfirmed(AppointmentConfirmedEvent event) {
        publish(RabbitMQConstants.RK_APPOINTMENTS_CONFIRMED, event);
    }

    public void publishPaymentSucceeded(PaymentSucceededEvent event) {
        publish(RabbitMQConstants.RK_PAYMENTS_SUCCEEDED, event);
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        publish(RabbitMQConstants.RK_PAYMENTS_FAILED, event);
    }

    private void publish(String routingKey, Object event) {
        if (rabbitTemplate == null) {
            deliverInProcess(routingKey, event);
            return;
        }
        try {
            rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE, routingKey, event);
            log.debug("[Messaging] Published: {}", routingKey);
        } catch (Exception e) {
            log.error("[Messaging] Failed to publish {}: {}", routingKey, e.getMessage());
            deliverInProcess(routingKey, event);
        }
    }

    private void deliverInProcess(String routingKey, Object event) {
        try {
            localEvents.publishEvent(event);
        } catch (Exception e) {
            log.error("[Messaging] In-process delivery of {} failed: {}", routingKey, e.getMessage());
        }
    }
}

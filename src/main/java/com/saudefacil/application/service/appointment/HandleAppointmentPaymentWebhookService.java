package com.saudefacil.application.service.appointment;

import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.core.messaging.EventPublisher;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.event.PaymentFailedEvent;
import com.saudefacil.domain.event.PaymentSucceededEvent;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentPaymentRefundPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import com.saudefacil.application.port.in.appointment.HandlePaymentWebhookUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class HandleAppointmentPaymentWebhookService implements HandlePaymentWebhookUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final BusinessMetrics businessMetrics;
    private final EventPublisher eventPublisher;
    private final AppointmentNotificationPort appointmentNotification;
    private final AppointmentPaymentRefundPort refundPort;

    @Transactional
    public void execute(Map<String, Object> body) {
        String type = String.valueOf(body.getOrDefault("type", ""));
        if (!"payment".equals(type)) return;

        Object dataObj = body.get("data");
        if (!(dataObj instanceof Map<?, ?> data)) return;

        Object idObj = data.get("id");
        String paymentId = idObj != null ? String.valueOf(idObj) : "";
        // Payment ids are numeric: anything else can never be found, so it is not worth a retry.
        if (!paymentId.matches("\\d{1,18}")) return;

        Payment payment = fetchPayment(Long.parseLong(paymentId));

        String externalRef = payment.getExternalReference();
        if (externalRef == null || !externalRef.startsWith("appointment|")) return;

        String appointmentId = externalRef.split("\\|")[1];

        if ("refunded".equals(payment.getStatus()) || "charged_back".equals(payment.getStatus())) {
            markRefunded(appointmentId, paymentId);
            return;
        }

        if (!"approved".equals(payment.getStatus())) {
            if (isAlreadyPaid(appointmentId)) {
                log.info("[PaymentWebhook] Rejected payment {} ignored: appointment {} is already PAID", paymentId, appointmentId);
                return;
            }
            log.info("Pagamento {} status {} para consulta {} — sem mudança", paymentId, payment.getStatus(), appointmentId);
            businessMetrics.recordPaymentFailed();
            appointmentRepository.findById(appointmentId).ifPresent(appointment ->
                eventPublisher.publishPaymentFailed(new PaymentFailedEvent(
                    UUID.randomUUID().toString(),
                    appointmentId,
                    appointment.getPatient().getId(),
                    appointment.getPatient().getUser().getName(),
                    appointment.getPatient().getUser().getEmail(),
                    appointment.getPaymentAmount(),
                    "BRL",
                    LocalDateTime.now().toString()
                ))
            );
            return;
        }

        appointmentRepository.findById(appointmentId).ifPresent(appointment -> {
            if (appointment.getPaymentStatus() == AppointmentPaymentStatus.PAID) {
                log.info("[PaymentWebhook] Duplicate webhook for already-PAID appointment {}", appointmentId);
                return;
            }
            if (!coversPrice(payment.getTransactionAmount(), appointment.getPaymentAmount())) {
                log.error("[PaymentWebhook] Amount mismatch for appointment {}: paid {} but price is {} (payment {})",
                        appointmentId, payment.getTransactionAmount(), appointment.getPaymentAmount(), paymentId);
                businessMetrics.recordPaymentFailed();
                return;
            }
            appointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
            appointment.setPaymentId(paymentId);
            appointmentRepository.save(appointment);
            businessMetrics.recordPaymentSucceeded();
            if (appointment.getStatus() == AppointmentStatus.CANCELED) {
                // The money arrived, but the appointment is gone: no confirmation. It is refunded automatically;
                // only when that request fails does the payment stay flagged for a manual refund.
                if (!refundAutomatically(appointmentId, paymentId)) {
                    log.error("[PaymentWebhook] Payment {} approved for CANCELED appointment {}: refund manually",
                            paymentId, appointmentId);
                    appointmentNotification.notifyPaidCanceledAppointment(appointment);
                }
                return;
            }
            log.info("Consulta {} marcada como PAID via pagamento {}", appointmentId, paymentId);
            publishPaymentSucceeded(appointment, paymentId);
        });
    }

    /**
     * The key is derived from the payment, so a redelivered webhook asks MercadoPago for the same refund again.
     * Returns false when the refund request failed.
     */
    private boolean refundAutomatically(String appointmentId, String paymentId) {
        try {
            refundPort.refund(paymentId, "appointment-refund-" + paymentId);
            log.info("[PaymentWebhook] Automatic refund requested for payment {} of CANCELED appointment {}",
                    paymentId, appointmentId);
            return true;
        } catch (Exception e) {
            log.error("[PaymentWebhook] Automatic refund failed for payment {} of CANCELED appointment {}: {}",
                    paymentId, appointmentId, e.getMessage(), e);
            return false;
        }
    }

    private boolean isAlreadyPaid(String appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .map(appointment -> appointment.getPaymentStatus() == AppointmentPaymentStatus.PAID)
                .orElse(false);
    }

    /** Only the payment that paid the appointment can undo it. */
    private void markRefunded(String appointmentId, String paymentId) {
        appointmentRepository.findById(appointmentId)
                .filter(appointment -> paymentId.equals(appointment.getPaymentId()))
                .ifPresent(appointment -> {
                    appointment.setPaymentStatus(AppointmentPaymentStatus.REFUNDED);
                    appointmentRepository.save(appointment);
                    log.info("[PaymentWebhook] Appointment {} marked REFUNDED (payment {})", appointmentId, paymentId);
                });
    }

    private Payment fetchPayment(long paymentId) {
        try {
            return new PaymentClient().get(paymentId);
        } catch (Exception e) {
            throw new MercadoPagoLookupException("Could not fetch payment " + paymentId + " from MercadoPago", e);
        }
    }

    // The price is fixed server-side when the preference is created; never mark an appointment as
    // paid for less than that (e.g. a payment made on a tampered or stale preference).
    private boolean coversPrice(BigDecimal paid, BigDecimal price) {
        if (price == null) return true;
        return paid != null && paid.compareTo(price) >= 0;
    }

    private void publishPaymentSucceeded(Appointment appointment, String paymentId) {
        try {
            eventPublisher.publishPaymentSucceeded(new PaymentSucceededEvent(
                UUID.randomUUID().toString(),
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getUser().getName(),
                appointment.getPatient().getUser().getEmail(),
                appointment.getPaymentAmount(),
                "BRL",
                appointment.getChosenPaymentMethod() != null
                    ? appointment.getChosenPaymentMethod().name() : "MERCADOPAGO",
                paymentId,
                LocalDateTime.now().toString()
            ));
        } catch (Exception e) {
            log.error("Failed to publish PaymentSucceededEvent for appointment {}: {}", appointment.getId(), e.getMessage());
        }
    }
}

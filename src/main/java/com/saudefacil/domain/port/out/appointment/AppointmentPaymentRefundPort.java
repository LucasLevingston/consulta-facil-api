package com.saudefacil.domain.port.out.appointment;

public interface AppointmentPaymentRefundPort {

    /**
     * Requests a full refund of an approved appointment payment.
     * The same idempotency key always refers to the same refund, so a retried request never refunds twice.
     *
     * @throws RuntimeException when the provider rejects or cannot process the request
     */
    void refund(String paymentId, String idempotencyKey);
}

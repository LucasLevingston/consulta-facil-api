package com.consultafacil.application.port.in.billing;

import com.consultafacil.api.dto.billing.payment.BillingPaymentResponseDTO;

public interface HandleBillingPaymentWebhookUseCase {
    /**
     * Applies the status that Mercado Pago reports for the payment. The id must be the signed data.id;
     * no status or amount from the notification body is trusted.
     */
    BillingPaymentResponseDTO execute(String mpPaymentId);
}

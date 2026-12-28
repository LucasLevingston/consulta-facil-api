package com.consultafacil.application.service.billing;

import com.consultafacil.api.dto.billing.payment.BillingPaymentResponseDTO;
import com.consultafacil.application.port.in.billing.HandleBillingPaymentWebhookUseCase;
import com.consultafacil.application.port.in.commission.HandlePaymentPaidCommissionUseCase;
import com.consultafacil.core.exception.MercadoPagoLookupException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.BillingPayment;
import com.consultafacil.domain.enums.BillingPaymentStatus;
import com.consultafacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class HandleBillingPaymentWebhookService implements HandleBillingPaymentWebhookUseCase {

    private final BillingPaymentRepositoryPort paymentRepository;
    private final HandlePaymentPaidCommissionUseCase handlePaymentPaidCommissionUseCase;
    private final BillingPaymentMapper mapper;

    @Override
    @Transactional
    public BillingPaymentResponseDTO execute(String mpPaymentId) {
        BillingPayment payment = paymentRepository.findByGatewayPaymentId(mpPaymentId)
                .orElseThrow(() -> new ResourceNotFoundException("BillingPayment", mpPaymentId));
        Payment mpPayment = fetchFromMercadoPago(mpPaymentId);

        boolean wasPending = payment.getStatus() == BillingPaymentStatus.PENDING;
        payment.setStatus(resolveStatus(mpPayment, payment));
        if (payment.getStatus() == BillingPaymentStatus.PAID && payment.getPaidAt() == null) {
            payment.setPaidAt(LocalDateTime.now());
        }
        BillingPayment saved = paymentRepository.save(payment);
        if (wasPending && saved.getStatus() == BillingPaymentStatus.PAID && saved.getPayerId() != null) {
            handlePaymentPaidCommissionUseCase.execute(saved.getId(), saved.getAmount(), saved.getPayerId());
        }
        return mapper.toDTO(saved);
    }

    private Payment fetchFromMercadoPago(String mpPaymentId) {
        try {
            return new PaymentClient().get(Long.parseLong(mpPaymentId));
        } catch (Exception e) {
            throw new MercadoPagoLookupException("Could not fetch payment " + mpPaymentId + " from MercadoPago", e);
        }
    }

    /** Maps the Mercado Pago status to ours; an unknown or pending status leaves the payment as it is. */
    private BillingPaymentStatus resolveStatus(Payment mpPayment, BillingPayment payment) {
        String mpStatus = mpPayment.getStatus();
        if (mpStatus == null) {
            return payment.getStatus();
        }
        return switch (mpStatus) {
            case "approved" -> coversAmount(mpPayment.getTransactionAmount(), payment.getAmount())
                    ? BillingPaymentStatus.PAID
                    : payment.getStatus();
            case "rejected" -> BillingPaymentStatus.FAILED;
            case "cancelled" -> BillingPaymentStatus.CANCELED;
            case "refunded", "charged_back" -> BillingPaymentStatus.REFUNDED;
            default -> payment.getStatus();
        };
    }

    // Never mark a payment as PAID for less than the price stored when it was created.
    private boolean coversAmount(BigDecimal paid, BigDecimal price) {
        if (price == null) return true;
        if (paid == null || paid.compareTo(price) < 0) {
            log.error("[BillingPaymentWebhook] Amount mismatch: paid {} but price is {}", paid, price);
            return false;
        }
        return true;
    }
}

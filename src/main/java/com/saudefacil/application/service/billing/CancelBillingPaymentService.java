package com.saudefacil.application.service.billing;

import com.saudefacil.api.dto.billing.payment.BillingPaymentResponseDTO;
import com.saudefacil.application.port.in.billing.CancelBillingPaymentUseCase;
import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.saudefacil.domain.port.out.billing.PaymentGatewayPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelBillingPaymentService implements CancelBillingPaymentUseCase {

    private final BillingPaymentRepositoryPort paymentRepository;
    private final PaymentGatewayPort paymentGateway;
    private final BillingPaymentFinder finder;
    private final BillingPaymentMapper mapper;

    @Override
    @Transactional
    public BillingPaymentResponseDTO execute(String id) {
        BillingPayment payment = finder.findOrThrow(id);
        BillingPayment cancelled = paymentGateway.cancelPayment(payment.getGatewayPaymentId());
        payment.setStatus(cancelled.getStatus());
        return mapper.toDTO(paymentRepository.save(payment));
    }
}

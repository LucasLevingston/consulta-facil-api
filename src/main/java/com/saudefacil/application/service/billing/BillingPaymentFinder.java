package com.saudefacil.application.service.billing;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.BillingPayment;
import com.saudefacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BillingPaymentFinder {

    private final BillingPaymentRepositoryPort paymentRepository;

    public BillingPayment findOrThrow(String id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("BillingPayment", id));
    }
}

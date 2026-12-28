package com.saudefacil.domain.port.out.subscription;

import com.saudefacil.domain.entity.SubscriptionPayment;

import java.time.LocalDateTime;
import java.util.List;

public interface SubscriptionPaymentRepositoryPort {
    SubscriptionPayment save(SubscriptionPayment payment);
    List<SubscriptionPayment> findByPaidAtBetween(LocalDateTime start, LocalDateTime end);
    List<SubscriptionPayment> findBySubscriptionId(String subscriptionId);
    boolean existsByMpPaymentId(String mpPaymentId);
}

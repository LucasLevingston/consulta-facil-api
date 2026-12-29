package com.saudefacil.application.service.user;

import com.saudefacil.domain.port.out.billing.BillingPaymentRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionPaymentRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.saudefacil.application.service.user.ExportRowUtils.row;

/** What the holder paid, without identifiers of the payment gateway. */
@Component
@RequiredArgsConstructor
public class PaymentsExporter {

    private final BillingPaymentRepositoryPort payments;
    private final SubscriptionRepositoryPort subscriptions;
    private final SubscriptionPaymentRepositoryPort subscriptionPayments;

    public Map<String, Object> export(String userId) {
        return row(
                "payments", payments.findByPayerId(userId).stream().map(p -> row(
                        "description", p.getDescription(), "amount", p.getAmount(), "currency", p.getCurrency(),
                        "method", p.getPaymentMethod(), "status", p.getStatus(),
                        "createdAt", p.getCreatedAt(), "paidAt", p.getPaidAt())).toList(),
                "subscription", subscriptions.findByUserId(userId).map(s -> row(
                        "plan", s.getPlan(), "status", s.getStatus(), "createdAt", s.getCreatedAt(),
                        "expiresAt", s.getExpiresAt(),
                        "payments", subscriptionPayments.findBySubscriptionId(s.getId()).stream().map(p -> row(
                                "amount", p.getGrossAmount(), "method", p.getPaymentMethod(),
                                "paidAt", p.getPaidAt())).toList())).orElse(null));
    }
}

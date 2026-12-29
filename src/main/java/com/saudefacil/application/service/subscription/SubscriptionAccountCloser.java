package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ends the subscription of an account being closed. A Mercado Pago failure propagates, so the account
 * is never removed while it may still be charged.
 */
@Component
@RequiredArgsConstructor
public class SubscriptionAccountCloser {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final SubscriptionPreapprovalCanceller preapprovalCanceller;

    public void close(String userId) {
        subscriptionRepository.findByUserId(userId).ifPresent(this::end);
    }

    private void end(Subscription subscription) {
        preapprovalCanceller.cancel(subscription.getMpPreapprovalId());
        if (subscription.getPendingCheckout() != null) {
            preapprovalCanceller.cancel(subscription.getPendingCheckout().getPreapprovalId());
            subscription.setPendingCheckout(null);
        }
        subscription.setCancelAtPeriodEnd(true);
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscriptionRepository.save(subscription);
    }
}

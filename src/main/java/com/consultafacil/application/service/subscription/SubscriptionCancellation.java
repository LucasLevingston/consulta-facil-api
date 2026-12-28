package com.consultafacil.application.service.subscription;

import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.enums.SubscriptionStatus;
import com.consultafacil.domain.exception.InvalidStateException;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Cancellation shared by the user and admin flows: stops the charges, keeps the period already paid. */
@Component
@RequiredArgsConstructor
public class SubscriptionCancellation {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final SubscriptionPreapprovalCanceller preapprovalCanceller;

    public void cancel(Subscription subscription) {
        if (subscription.getStatus() == SubscriptionStatus.CANCELLED) {
            throw new InvalidStateException("ALREADY_CANCELLED: Assinatura já está cancelada");
        }
        if (subscription.getStatus() == SubscriptionStatus.EXPIRED) {
            throw new InvalidStateException("ALREADY_EXPIRED: Assinatura já expirou");
        }

        preapprovalCanceller.cancel(subscription.getMpPreapprovalId());
        if (subscription.getPendingCheckout() != null) {
            preapprovalCanceller.cancel(subscription.getPendingCheckout().getPreapprovalId());
            subscription.setPendingCheckout(null);
        }

        subscription.setCancelAtPeriodEnd(true);
        if (hasNoPaidPeriod(subscription)) {
            subscription.setStatus(SubscriptionStatus.CANCELLED);
        }
        subscriptionRepository.save(subscription);
    }

    private boolean hasNoPaidPeriod(Subscription subscription) {
        return subscription.getStatus() == SubscriptionStatus.PENDING
                || (subscription.getExpiresAt() == null && subscription.getMpPreapprovalId() != null);
    }
}

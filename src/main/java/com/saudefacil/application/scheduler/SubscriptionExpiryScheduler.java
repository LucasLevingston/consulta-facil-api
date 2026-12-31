package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionExpiryScheduler {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final EmailPort emailPort;
    private final PlanRepositoryPort planRepository;

    @Value("${app.url:http://localhost:3000}")
    private String appUrl;

    /** Used only when the plan is no longer in the catalog; the live Plan.name is preferred. */
    private static final Map<String, String> PLAN_LABELS = Map.of(
            "free",    "Gratuito",
            "starter", "Starter",
            "pro",     "Pro",
            "clinic",  "Clínica");

    /** Time a recurring subscription waits for its renewal charge before expiring. */
    private static final int RENEWAL_GRACE_DAYS = 3;

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void expireSubscriptions() {
        List<Subscription> expired = subscriptionRepository.findActiveExpiredBefore(LocalDateTime.now());
        if (expired.isEmpty()) return;

        log.info("[SubscriptionExpiry] Expiring {} subscription(s)", expired.size());
        for (Subscription subscription : expired) {
            if (isAwaitingRenewal(subscription)) continue;
            boolean chosenCancel = subscription.isCancelAtPeriodEnd();
            subscription.setStatus(chosenCancel ? SubscriptionStatus.CANCELLED : SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(subscription);
            log.info("[SubscriptionExpiry] Subscription {} ended ({}) for userId={}",
                subscription.getId(), subscription.getStatus(), subscription.getUser().getId());
            // Whoever cancelled on purpose is not asked to renew.
            if (!chosenCancel) {
                sendExpiryEmail(subscription);
            }
        }
    }

    private boolean isAwaitingRenewal(Subscription subscription) {
        return !subscription.isCancelAtPeriodEnd()
                && subscription.getMpPreapprovalId() != null
                && subscription.getExpiresAt().isAfter(LocalDateTime.now().minusDays(RENEWAL_GRACE_DAYS));
    }

    private String planLabel(String planId) {
        return planRepository.findBySlug(planId)
                .map(Plan::getName)
                .orElseGet(() -> PLAN_LABELS.getOrDefault(planId, planId));
    }

    private void sendExpiryEmail(Subscription subscription) {
        try {
            String email = subscription.getUser().getEmail();
            String name  = subscription.getUser().getName();
            String label = planLabel(subscription.getPlanId());
            String renewUrl = appUrl + "/planos";
            emailPort.sendSubscriptionExpired(email, name, label, renewUrl);
        } catch (Exception e) {
            log.error("[SubscriptionExpiry] Failed to send expiry email for subscription {}: {}",
                subscription.getId(), e.getMessage());
        }
    }
}

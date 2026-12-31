package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TrialExpiryScheduler {

    private final SubscriptionRepositoryPort subscriptionRepository;

    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void expireTrials() {
        LocalDateTime now = LocalDateTime.now();
        List<Subscription> expired = subscriptionRepository.findExpiredTrialsBefore(now);
        if (expired.isEmpty()) return;
        for (Subscription sub : expired) {
            if (sub.hasUnexpiredPaidPeriod(now)) {
                // Paid after the trial began (rows written before the payment handler cleared the trial date):
                // the paid period stands, so only the stale trial date is removed.
                sub.setTrialEndsAt(null);
                subscriptionRepository.save(sub);
                log.info("[TrialExpiry] Cleared stale trial date of paid userId={}", sub.getUser().getId());
                continue;
            }
            log.info("[TrialExpiry] Downgrading expired trial of userId={} to FREE", sub.getUser().getId());
            sub.setPlan(SubscriptionPlan.FREE);
            sub.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(sub);
        }
    }
}

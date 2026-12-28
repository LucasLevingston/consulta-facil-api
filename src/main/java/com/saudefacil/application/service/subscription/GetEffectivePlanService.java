package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class GetEffectivePlanService {

    private final SubscriptionRepositoryPort subscriptionRepository;

    public SubscriptionPlan execute(String userId) {
        return subscriptionRepository.findByUserId(userId)
                .map(sub -> {
                    if (sub.getTrialEndsAt() != null && sub.getTrialEndsAt().isAfter(LocalDateTime.now())) {
                        return SubscriptionPlan.PROFESSIONAL;
                    }
                    if (sub.getStatus() == SubscriptionStatus.ACTIVE) {
                        return sub.getPlan();
                    }
                    return SubscriptionPlan.FREE;
                })
                .orElse(SubscriptionPlan.FREE);
    }
}

package com.saudefacil.adapter.out.persistence.analytics;

import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.analytics.SubscriptionAnalyticsPort;
import com.saudefacil.domain.repository.analytics.SubscriptionAnalyticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SubscriptionAnalyticsRepositoryAdapter implements SubscriptionAnalyticsPort {

    private final SubscriptionAnalyticsRepository subscriptionAnalyticsRepository;

    @Override
    public long countSince(LocalDateTime since) {
        return subscriptionAnalyticsRepository.countSince(since);
    }

    @Override
    public long countByStatusSince(SubscriptionStatus status, LocalDateTime since) {
        return subscriptionAnalyticsRepository.countByStatusSince(status, since);
    }

    @Override
    public List<Object[]> groupByStatusSince(LocalDateTime since) {
        return subscriptionAnalyticsRepository.groupByStatusSince(since);
    }

    @Override
    public List<Object[]> groupByPlanSince(LocalDateTime since) {
        return subscriptionAnalyticsRepository.groupByPlanSince(since);
    }
}

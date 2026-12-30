package com.saudefacil.domain.port.out.analytics;

import com.saudefacil.domain.enums.SubscriptionStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface SubscriptionAnalyticsPort {

    long countSince(LocalDateTime since);

    long countByStatusSince(SubscriptionStatus status, LocalDateTime since);

    List<Object[]> groupByStatusSince(LocalDateTime since);

    List<Object[]> groupByPlanSince(LocalDateTime since);
}

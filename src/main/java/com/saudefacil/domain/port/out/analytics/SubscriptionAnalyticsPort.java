package com.saudefacil.domain.port.out.analytics;

import com.saudefacil.domain.enums.SubscriptionStatus;

import java.util.List;

public interface SubscriptionAnalyticsPort {

    long count();

    long countByStatus(SubscriptionStatus status);

    List<Object[]> groupByStatus();

    List<Object[]> groupByPlan();
}

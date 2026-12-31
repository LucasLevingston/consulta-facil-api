package com.saudefacil.application.port.in.analytics;

import com.saudefacil.api.dto.analytics.SubscriptionAnalyticsDTO;
import com.saudefacil.domain.enums.AnalyticsPeriod;

public interface SubscriptionAnalyticsUseCase {
    SubscriptionAnalyticsDTO getSubscriptionAnalytics(AnalyticsPeriod period);
}

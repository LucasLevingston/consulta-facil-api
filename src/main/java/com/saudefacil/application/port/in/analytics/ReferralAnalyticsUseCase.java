package com.saudefacil.application.port.in.analytics;

import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.api.dto.analytics.ReferralAnalyticsDTO;

public interface ReferralAnalyticsUseCase {
    ReferralAnalyticsDTO getReferralAnalytics(AnalyticsPeriod period);
}

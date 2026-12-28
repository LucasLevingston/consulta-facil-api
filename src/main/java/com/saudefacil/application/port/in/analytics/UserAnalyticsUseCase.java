package com.saudefacil.application.port.in.analytics;

import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.api.dto.analytics.UserAnalyticsDTO;

public interface UserAnalyticsUseCase {
    UserAnalyticsDTO getUserAnalytics(AnalyticsPeriod period);
}

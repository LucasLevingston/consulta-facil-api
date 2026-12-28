package com.consultafacil.application.port.in.analytics;

import com.consultafacil.domain.enums.AnalyticsPeriod;
import com.consultafacil.api.dto.analytics.UserAnalyticsDTO;

public interface UserAnalyticsUseCase {
    UserAnalyticsDTO getUserAnalytics(AnalyticsPeriod period);
}

package com.saudefacil.application.port.in.analytics;

import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.api.dto.analytics.FinancialAnalyticsDTO;

public interface FinancialAnalyticsUseCase {
    FinancialAnalyticsDTO getFinancialAnalytics(AnalyticsPeriod period);
}

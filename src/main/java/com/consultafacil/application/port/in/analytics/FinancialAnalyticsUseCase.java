package com.consultafacil.application.port.in.analytics;

import com.consultafacil.domain.enums.AnalyticsPeriod;
import com.consultafacil.api.dto.analytics.FinancialAnalyticsDTO;

public interface FinancialAnalyticsUseCase {
    FinancialAnalyticsDTO getFinancialAnalytics(AnalyticsPeriod period);
}

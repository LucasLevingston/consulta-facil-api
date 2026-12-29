package com.saudefacil.application.port.in.analytics;

import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.api.dto.analytics.AppointmentAnalyticsDTO;

public interface AppointmentAnalyticsUseCase {
    AppointmentAnalyticsDTO getAppointmentAnalytics(AnalyticsPeriod period);
}

package com.consultafacil.application.port.in.analytics;

import com.consultafacil.domain.enums.AnalyticsPeriod;
import com.consultafacil.api.dto.analytics.AppointmentAnalyticsDTO;

public interface AppointmentAnalyticsUseCase {
    AppointmentAnalyticsDTO getAppointmentAnalytics(AnalyticsPeriod period);
}

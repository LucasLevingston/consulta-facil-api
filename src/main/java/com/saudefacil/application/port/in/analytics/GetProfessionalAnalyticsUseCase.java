package com.saudefacil.application.port.in.analytics;

import com.saudefacil.api.dto.analytics.professional.ProfessionalAnalyticsDTO;

public interface GetProfessionalAnalyticsUseCase {
    ProfessionalAnalyticsDTO execute(String userId, String period);
}

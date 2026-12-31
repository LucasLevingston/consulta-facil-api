package com.saudefacil.api.dto.subscription;

import com.saudefacil.domain.enums.SubscriptionPlan;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class SubscriptionPlanInfoDTO {
    private SubscriptionPlan plan;
    private String name;
    private String tier; // plans.tier; plan maps STARTER to STARTER, PRO to PROFESSIONAL
    private BigDecimal monthlyPrice;
    private List<String> features;
    private int maxAppointmentsPerMonth; // -1 = unlimited
}

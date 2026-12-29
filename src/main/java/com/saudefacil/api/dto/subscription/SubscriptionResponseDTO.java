package com.saudefacil.api.dto.subscription;

import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SubscriptionResponseDTO {
    private String id;
    private String planId;
    private SubscriptionPlan plan;
    private SubscriptionStatus status;
    private LocalDateTime expiresAt;
    private Long trialDaysRemaining; // null if no trial
    private boolean cancelAtPeriodEnd;
    private LocalDateTime createdAt;
}

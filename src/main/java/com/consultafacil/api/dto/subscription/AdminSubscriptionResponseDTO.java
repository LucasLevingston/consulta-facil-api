package com.consultafacil.api.dto.subscription;

import com.consultafacil.domain.enums.SubscriptionPlan;
import com.consultafacil.domain.enums.SubscriptionStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminSubscriptionResponseDTO {
    private String id;
    private String userId;
    private String userEmail;
    private String planId;
    private String planName;
    private SubscriptionPlan plan;
    private SubscriptionStatus status;
    private LocalDateTime expiresAt;
    private Long trialDaysRemaining;
    private boolean cancelAtPeriodEnd;
    private LocalDateTime createdAt;
    private String ownerType;
}

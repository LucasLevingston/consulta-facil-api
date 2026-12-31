package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.PlanStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "plans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false, length = 50)
    private String slug;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 30)
    private String tier;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_period", nullable = false)
    private BillingPeriod billingPeriod;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    @Builder.Default
    private int frequency = 1;

    @Column(name = "frequency_type", nullable = false, length = 20)
    @Builder.Default
    private String frequencyType = "months";

    @Column(columnDefinition = "TEXT")
    private String features;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PlanStatus status = PlanStatus.ACTIVE;

    @Column(name = "consultation_fee_rate", nullable = false, precision = 5, scale = 4)
    @Builder.Default
    private BigDecimal consultationFeeRate = new BigDecimal("0.0200");

    @Column(name = "max_appointments")
    private Integer maxAppointments;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 0;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Tiers accepted by the catalog (seeds V40 and later). */
    public static final Set<String> KNOWN_TIERS = Set.of("FREE", "STARTER", "PRO", "CLINIC");

    public static boolean isKnownTier(String tier) {
        return tier != null && KNOWN_TIERS.contains(tier.trim().toUpperCase());
    }

    public SubscriptionPlan subscriptionPlan() {
        return switch (tier.toUpperCase()) {
            case "FREE" -> SubscriptionPlan.FREE;
            case "STARTER" -> SubscriptionPlan.STARTER;
            case "PRO" -> SubscriptionPlan.PROFESSIONAL;
            case "CLINIC" -> SubscriptionPlan.CLINIC;
            // Never grant a tier by default: an unknown tier is a catalog error, not PROFESSIONAL.
            default -> throw new IllegalStateException(
                    "Plano '" + slug + "' tem tier desconhecido: '" + tier + "'");
        };
    }

    public BigDecimal priceAfter(BigDecimal discount) {
        return discount == null ? price : price.subtract(discount);
    }

    public int durationDays() {
        return switch (billingPeriod) {
            case ANNUAL -> 365;
            case SEMIANNUAL -> 180;
            default -> 30;
        };
    }
}

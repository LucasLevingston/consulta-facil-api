package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "subscriptions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private String id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    @ToString.Exclude
    private User user;

    @Column(name = "plan_id", nullable = false)
    private String planId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SubscriptionPlan plan = SubscriptionPlan.FREE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SubscriptionStatus status = SubscriptionStatus.PENDING;

    @Column(name = "trial_ends_at")
    private LocalDateTime trialEndsAt;

    @Column(name = "cancel_at_period_end", nullable = false)
    @Builder.Default
    private boolean cancelAtPeriodEnd = false;

    @Column(name = "mp_preference_id")
    private String mpPreferenceId;

    @Column(name = "mp_payment_id")
    private String mpPaymentId;

    @Column(name = "mp_preapproval_id", unique = true)
    private String mpPreapprovalId;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "seller_id")
    private String sellerId;

    @Column(name = "referral_slug", length = 20)
    private String referralSlug;

    @Column(name = "coupon_id")
    private String couponId;

    @Column(name = "discount_applied", precision = 10, scale = 2)
    private java.math.BigDecimal discountApplied;

    @Embedded
    private PendingCheckout pendingCheckout;

    @Embedded
    private PaidPeriod paidPeriod;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Stores a new checkout. A subscription that is not active becomes PENDING; an active one is untouched. */
    public void startCheckout(PendingCheckout checkout) {
        this.pendingCheckout = checkout;
        if (status != SubscriptionStatus.ACTIVE) {
            this.planId = checkout.getPlanId();
            this.status = SubscriptionStatus.PENDING;
        }
    }

    public boolean isAwaitingAuthorization(String preapprovalId) {
        return pendingCheckout != null && preapprovalId.equals(pendingCheckout.getPreapprovalId());
    }

    /**
     * A paid period still covers the subscription. A trial date left over from before the payment
     * does not count: the paid period is what the subscription is entitled to.
     */
    public boolean hasUnexpiredPaidPeriod(LocalDateTime now) {
        return status == SubscriptionStatus.ACTIVE && expiresAt != null && expiresAt.isAfter(now);
    }

    /** The free trial applies only while it runs and no paid period covers the subscription. */
    public boolean isInTrial(LocalDateTime now) {
        return trialEndsAt != null && trialEndsAt.isAfter(now) && !hasUnexpiredPaidPeriod(now);
    }

    /** Moves the authorized checkout into the subscription itself. */
    public void promotePendingCheckout() {
        this.planId = pendingCheckout.getPlanId();
        this.mpPreapprovalId = pendingCheckout.getPreapprovalId();
        this.couponId = pendingCheckout.getCouponId();
        this.discountApplied = pendingCheckout.getDiscountApplied();
        if (pendingCheckout.getReferralSlug() != null) {
            this.referralSlug = pendingCheckout.getReferralSlug();
        }
        this.pendingCheckout = null;
    }
}

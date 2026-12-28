package com.consultafacil.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Checkout awaiting Mercado Pago authorization. It never replaces the current subscription until authorized. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PendingCheckout {

    @Column(name = "pending_plan_id")
    private String planId;

    @Column(name = "pending_preapproval_id", unique = true)
    private String preapprovalId;

    @Column(name = "pending_coupon_id")
    private String couponId;

    @Column(name = "pending_discount", precision = 10, scale = 2)
    private BigDecimal discountApplied;

    @Column(name = "pending_referral_slug", length = 20)
    private String referralSlug;
}

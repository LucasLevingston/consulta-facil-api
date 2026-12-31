package com.saudefacil.application.service.subscription;

import com.saudefacil.application.port.in.subscription.HandlePreapprovalWebhookUseCase;
import com.saudefacil.application.port.in.coupon.RecordCouponUseUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.domain.entity.PaidPeriod;
import com.saudefacil.domain.entity.PendingCheckout;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.PlanCredit;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.mercadopago.client.preapproval.PreapprovalClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionPreapprovalWebhookHandler implements HandlePreapprovalWebhookUseCase {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final PlanRepositoryPort planRepository;
    private final RecordCouponUseUseCase recordCouponUseUseCase;
    private final SubscriptionSellerSaleLinker sellerSaleLinker;
    private final SubscriptionPreapprovalCanceller preapprovalCanceller;
    private final CouponRepositoryPort couponRepository;
    private final CouponUsageRepositoryPort couponUsageRepository;

    @Override
    public void execute(String preapprovalId) {
        String status = fetchStatus(preapprovalId);

        subscriptionRepository.findByMpPreapprovalId(preapprovalId)
                .or(() -> subscriptionRepository.findByPendingPreapprovalId(preapprovalId))
                .ifPresentOrElse(sub -> apply(sub, preapprovalId, status),
                        () -> log.warn("[Subscription] Preapproval {} not found in DB", preapprovalId));
    }

    private String fetchStatus(String preapprovalId) {
        try {
            return new PreapprovalClient().get(preapprovalId).getStatus();
        } catch (Exception e) {
            throw new MercadoPagoLookupException("Could not fetch preapproval " + preapprovalId, e);
        }
    }

    private void apply(Subscription sub, String preapprovalId, String status) {
        // The API reference spells it "canceled"; "cancelled" is also sent.
        if ("cancelled".equals(status) || "canceled".equals(status) || "paused".equals(status)) {
            stop(sub, preapprovalId);
        } else if ("authorized".equals(status)) {
            authorize(sub, preapprovalId);
        }
    }

    private void stop(Subscription sub, String preapprovalId) {
        // A closed account was already stopped, and its records stay as they are.
        if (sub.getUser().getDeletedAt() != null) return;
        if (sub.isAwaitingAuthorization(preapprovalId)) {
            sub.setPendingCheckout(null);
            if (sub.getStatus() == SubscriptionStatus.PENDING) {
                sub.setStatus(SubscriptionStatus.CANCELLED);
            }
        } else if (sub.getStatus() == SubscriptionStatus.ACTIVE && sub.getExpiresAt() != null
                && sub.getExpiresAt().isAfter(LocalDateTime.now())) {
            sub.setCancelAtPeriodEnd(true);
        } else {
            sub.setStatus(SubscriptionStatus.CANCELLED);
        }
        subscriptionRepository.save(sub);
        log.info("[Subscription] Preapproval {} stopped for userId={}", preapprovalId, sub.getUser().getId());
    }

    private void authorize(Subscription sub, String preapprovalId) {
        if (sub.isAwaitingAuthorization(preapprovalId)) {
            LocalDateTime now = LocalDateTime.now();
            if (sub.getPendingCheckout().isCreditStale(now)) {
                discardStaleCheckout(sub, preapprovalId);
                return;
            }
            if (couponExhausted(sub.getPendingCheckout().getCouponId(), sub.getUser().getId())) {
                discardExhaustedCoupon(sub, preapprovalId);
                return;
            }
            if (!reserveCoupon(sub.getPendingCheckout().getCouponId(), sub,
                    sub.getPendingCheckout().getDiscountApplied())) {
                discardExhaustedCoupon(sub, preapprovalId);
                return;
            }
            // Cancel the replaced plan first: if it fails nothing is saved and MercadoPago retries.
            if (!preapprovalId.equals(sub.getMpPreapprovalId())) {
                preapprovalCanceller.cancel(sub.getMpPreapprovalId());
            }
            PlanCredit credit = creditForPendingPlan(sub, now);
            LocalDateTime firstChargeAt = sub.getPendingCheckout().getFirstChargeAt();
            boolean keepsPeriod = hasPaidPeriodOfPendingPlan(sub);
            sub.promotePendingCheckout();
            if (credit == null) {
                activate(sub, preapprovalId, keepsPeriod);
            } else {
                applyCredit(sub, credit, firstChargeAt, now);
                activate(sub, preapprovalId, true);
            }
        } else if (sub.getStatus() == SubscriptionStatus.PENDING && sub.getPendingCheckout() == null) {
            if (couponExhausted(sub.getCouponId(), sub.getUser().getId())) {
                discardExhaustedCoupon(sub, preapprovalId);
                return;
            }
            if (!reserveCoupon(sub.getCouponId(), sub, sub.getDiscountApplied())) {
                discardExhaustedCoupon(sub, preapprovalId);
                return;
            }
            activate(sub, preapprovalId, false);
        } else if (sub.getStatus() == SubscriptionStatus.ACTIVE && sub.isCancelAtPeriodEnd()) {
            sub.setCancelAtPeriodEnd(false);
            subscriptionRepository.save(sub);
        }
    }

    private void discardStaleCheckout(Subscription sub, String preapprovalId) {
        preapprovalCanceller.cancel(preapprovalId);
        sub.setPendingCheckout(null);
        subscriptionRepository.save(sub);
        log.warn("[Subscription] Preapproval {} discarded: authorized after its credit expired", preapprovalId);
    }

    /**
     * The coupon limits are checked again when the payment is authorized: uses taken since the checkout
     * count, and a coupon that is spent is not applied. The authorization is cancelled, as for a stale checkout.
     */
    private boolean couponExhausted(String couponId, String userId) {
        if (couponId == null) return false;
        return couponRepository.findById(couponId)
                .map(coupon -> (coupon.getMaxUses() != null && coupon.getCurrentUses() >= coupon.getMaxUses())
                        || couponUsageRepository.countByUserIdAndCouponId(userId, coupon.getId())
                                >= coupon.getMaxUsesPerUser())
                .orElse(false);
    }

    /**
     * Takes the coupon use before anything is changed. The coupon row is locked while it is taken, so two
     * authorizations cannot both take the last use. Returns false when it is gone; a retry for the same
     * subscription finds its own use and takes nothing again.
     */
    private boolean reserveCoupon(String couponId, Subscription sub, BigDecimal discountApplied) {
        if (couponId == null) return true;
        try {
            recordCouponUseUseCase.execute(couponId, sub.getUser().getId(), sub.getId(), discountApplied);
            return true;
        } catch (BadRequestException e) {
            return false;
        }
    }

    private void discardExhaustedCoupon(Subscription sub, String preapprovalId) {
        preapprovalCanceller.cancel(preapprovalId);
        sub.setPendingCheckout(null);
        if (sub.getStatus() == SubscriptionStatus.PENDING) {
            sub.setStatus(SubscriptionStatus.CANCELLED);
        }
        subscriptionRepository.save(sub);
        log.warn("[Subscription] Preapproval {} discarded: coupon limit reached at authorization for userId={}",
                preapprovalId, sub.getUser().getId());
    }

    private PlanCredit creditForPendingPlan(Subscription sub, LocalDateTime now) {
        PendingCheckout checkout = sub.getPendingCheckout();
        return planRepository.findBySlug(checkout.getPlanId())
                .flatMap(plan -> PlanCredit.of(sub, plan.priceAfter(checkout.getDiscountApplied()),
                        plan.durationDays(), now))
                .orElse(null);
    }

    /**
     * The first charge is not marked as covering this time: it adds a period on top of the credit.
     * Access ends when that charge starts, so the stored charge date wins over a recomputed one.
     */
    private void applyCredit(Subscription sub, PlanCredit credit, LocalDateTime firstChargeAt, LocalDateTime now) {
        sub.setExpiresAt(firstChargeAt != null ? firstChargeAt : credit.accessUntil());
        sub.setPaidPeriod(new PaidPeriod(credit.value(), now, credit.paidUntil()));
    }

    private boolean hasPaidPeriodOfPendingPlan(Subscription sub) {
        // While the first charge is still to come, the current period was granted, not paid.
        boolean awaitingFirstCharge = sub.getMpPreapprovalId() != null
                && sub.getMpPreapprovalId().equals(sub.getMpPaymentId());
        return !awaitingFirstCharge
                && sub.getStatus() == SubscriptionStatus.ACTIVE
                && sub.getPendingCheckout().getPlanId().equals(sub.getPlanId())
                && sub.getExpiresAt() != null
                && sub.getExpiresAt().isAfter(LocalDateTime.now());
    }

    /** keepsPeriod: the current expiry already stands, so the coming charge adds a period on top of it. */
    private void activate(Subscription sub, String preapprovalId, boolean keepsPeriod) {
        Plan plan = planRepository.findBySlug(sub.getPlanId()).orElse(null);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setCancelAtPeriodEnd(false);
        sub.setTrialEndsAt(null);
        if (plan != null) {
            sub.setPlan(plan.subscriptionPlan());
        }
        if (!keepsPeriod) {
            // Marks that the first charge is still to come, so it does not add a second period.
            sub.setMpPaymentId(preapprovalId);
            // A period granted before any charge has no value to credit later.
            sub.setPaidPeriod(null);
            if (plan != null) {
                sub.setExpiresAt(LocalDateTime.now().plusDays(plan.durationDays()));
            }
        }
        subscriptionRepository.save(sub);
        log.info("[Subscription] Preapproval {} authorized for userId={}", preapprovalId, sub.getUser().getId());
        sellerSaleLinker.createSellerSaleIfPresent(sub);
    }
}

package com.saudefacil.application.service.subscription;

import java.math.BigDecimal;
import com.saudefacil.application.port.in.subscription.HandlePaymentApprovedUseCase;
import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.domain.entity.PaidPeriod;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionPaymentRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionPaymentApprovedHandler implements HandlePaymentApprovedUseCase {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final SubscriptionPaymentRepositoryPort subscriptionPaymentRepository;
    private final UserRepositoryPort userRepository;
    private final PlanRepositoryPort planRepository;
    private final SubscriptionPaymentRecorder paymentRecorder;
    private final SubscriptionRenewalNotifier renewalNotifier;

    @Override
    public void execute(String paymentId) {
        // Webhook notifications are replayable and their body is not covered by MercadoPago's
        // signature, so nothing from the payload is trusted: the payment is always fetched from
        // MercadoPago, must be approved, and is applied at most once.
        if (subscriptionPaymentRepository.existsByMpPaymentId(paymentId)) {
            log.info("[Subscription] Payment {} already applied — ignoring duplicate notification", paymentId);
            return;
        }
        Long numericId = parseId(paymentId);
        if (numericId == null) return;
        Payment payment = fetchPayment(numericId);
        // A card validation is refunded by MercadoPago and pays for nothing.
        if (!"approved".equals(payment.getStatus()) || "card_validation".equals(payment.getOperationType())) return;
        String ref = payment.getExternalReference();
        if (ref == null || !ref.contains("|")) return;

        String[] parts = ref.split("\\|");
        String userId = parts[0];
        String planId = parts[1];

        Plan plan = planRepository.findBySlug(planId).orElse(null);
        if (plan == null) return;

        Optional<Subscription> opt = subscriptionRepository.findByUserId(userId);
        Subscription subscription = opt.orElseGet(() -> userRepository.findById(userId)
                .map(u -> Subscription.builder().user(u).planId(planId).build()).orElse(null));
        if (subscription == null) return;

        LocalDateTime newExpiry = nextExpiry(subscription, plan);

        // The charged amount already carries any coupon.
        BigDecimal charged = payment.getTransactionAmount() != null ? payment.getTransactionAmount() : plan.getPrice();
        LocalDateTime now = LocalDateTime.now();
        BigDecimal unused = subscription.getPaidPeriod() == null
                ? BigDecimal.ZERO : subscription.getPaidPeriod().remainingValue(now);
        subscription.setPaidPeriod(new PaidPeriod(unused.add(charged), now, newExpiry));

        subscription.setPlanId(planId);
        subscription.setPlan(plan.subscriptionPlan());
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setMpPaymentId(paymentId);
        subscription.setExpiresAt(newExpiry);
        subscriptionRepository.save(subscription);
        log.info("[Subscription] Renewed for userId={} plan={} expiresAt={}", userId, planId, newExpiry);

        // The only place a subscription charge is recorded.
        paymentRecorder.recordPayment(subscription.getId(), paymentId, charged, "CREDIT_CARD");
        renewalNotifier.sendRenewalEmail(subscription.getUser(), plan, newExpiry);
    }

    private Long parseId(String paymentId) {
        try {
            return Long.parseLong(paymentId);
        } catch (NumberFormatException e) {
            log.warn("[Subscription] Ignoring non-numeric payment id {}", paymentId);
            return null;
        }
    }

    private Payment fetchPayment(Long paymentId) {
        try {
            return new PaymentClient().get(paymentId);
        } catch (Exception e) {
            throw new MercadoPagoLookupException("Could not fetch payment " + paymentId + " from MercadoPago", e);
        }
    }

    private LocalDateTime nextExpiry(Subscription subscription, Plan plan) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime current = subscription.getExpiresAt() != null && subscription.getExpiresAt().isAfter(now)
                ? subscription.getExpiresAt()
                : now;
        // First charge of a just-authorized preapproval pays for the period granted on authorization.
        boolean firstCharge = subscription.getMpPreapprovalId() != null
                && subscription.getMpPreapprovalId().equals(subscription.getMpPaymentId());
        if (!firstCharge) return current.plusDays(plan.durationDays());
        LocalDateTime fromNow = now.plusDays(plan.durationDays());
        return fromNow.isAfter(current) ? fromNow : current;
    }
}

package com.saudefacil.application.service.subscription;

import com.saudefacil.api.dto.coupon.CouponValidationResponseDTO;
import com.saudefacil.api.dto.subscription.CheckoutResponseDTO;
import com.saudefacil.application.port.in.subscription.CreateCheckoutUseCase;
import com.saudefacil.application.port.in.coupon.ValidateCouponUseCase;
import com.saudefacil.core.config.MercadoPagoConfig;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PendingCheckout;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.PlanCredit;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.mercadopago.client.preapproval.PreApprovalAutoRecurringCreateRequest;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.client.preapproval.PreapprovalCreateRequest;
import com.mercadopago.resources.preapproval.Preapproval;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionCheckoutService implements CreateCheckoutUseCase {

    private final PlanRepositoryPort planRepository;
    private final UserRepositoryPort userRepository;
    private final SubscriptionRepositoryPort subscriptionRepository;
    private final ValidateCouponUseCase validateCouponUseCase;
    private final MercadoPagoConfig mpConfig;
    private final SubscriptionPreapprovalCanceller preapprovalCanceller;

    @Override
    public CheckoutResponseDTO execute(String userId, String requestedPlan, String referralSlug, String couponCode) {
        // GET /plans exposes both id ("plan-pro") and slug ("pro"); the slug is what subscriptions store.
        Plan plan = planRepository.findBySlug(requestedPlan)
                .or(() -> planRepository.findById(requestedPlan))
                .orElseThrow(() -> new IllegalArgumentException("Invalid plan: " + requestedPlan));
        String planId = plan.getSlug();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (plan.getPrice().signum() <= 0) {
            throw new BadRequestException("O plano gratuito não precisa de checkout");
        }
        mpConfig.requireConfigured();

        BigDecimal finalPrice = plan.getPrice();
        String couponId = null;
        BigDecimal discountApplied = null;

        if (couponCode != null && !couponCode.isBlank()) {
            CouponValidationResponseDTO coupon = validateCouponUseCase.execute(couponCode, userId, planId, plan.getPrice());
            if (coupon.getFinalPrice() == null || coupon.getFinalPrice().signum() <= 0) {
                throw new BadRequestException("Este cupom zera o valor do plano, por isso não pode ser usado no checkout de assinatura");
            }
            finalPrice = coupon.getFinalPrice();
            couponId = coupon.getCouponId();
            discountApplied = coupon.getDiscountAmount();
        }

        LocalDateTime now = LocalDateTime.now();
        Subscription subscription = subscriptionRepository.findByUserId(userId)
                .orElse(Subscription.builder().user(user).build());
        PlanCredit credit = PlanCredit.of(subscription, finalPrice, plan.durationDays(), now).orElse(null);
        // With credit left, the new recurring charge only starts when the converted time ends.
        OffsetDateTime startDate = credit == null ? OffsetDateTime.now().plusSeconds(30)
                : credit.firstChargeAt(now).atZone(ZoneId.systemDefault()).toOffsetDateTime();

        try {
            PreApprovalAutoRecurringCreateRequest autoRecurring = PreApprovalAutoRecurringCreateRequest.builder()
                    .currencyId("BRL")
                    .transactionAmount(finalPrice)
                    .frequency(plan.getFrequency())
                    .frequencyType(plan.getFrequencyType())
                    .startDate(startDate)
                    .build();

            PreapprovalCreateRequest request = PreapprovalCreateRequest.builder()
                    .payerEmail(user.getEmail())
                    .reason(plan.getName())
                    .externalReference(userId + "|" + planId)
                    .backUrl(mpConfig.getSuccessUrl() + "?planId=" + planId)
                    .autoRecurring(autoRecurring)
                    .build();

            Preapproval preapproval = new PreapprovalClient().create(request);

            abandonPreviousCheckout(subscription);
            subscription.startCheckout(PendingCheckout.builder()
                    .planId(planId)
                    .preapprovalId(preapproval.getId())
                    .couponId(couponId)
                    .discountApplied(discountApplied)
                    .referralSlug(referralSlug != null && !referralSlug.isBlank()
                            ? referralSlug.trim().toUpperCase() : null)
                    .creditAt(credit == null ? null : now)
                    .firstChargeAt(credit == null ? null : credit.firstChargeAt(now))
                    .build());
            subscriptionRepository.save(subscription);

            return CheckoutResponseDTO.builder()
                    .checkoutUrl(preapproval.getInitPoint())
                    .preferenceId(preapproval.getId())
                    .build();

        } catch (Exception e) {
            log.error("Erro ao criar preapproval MP para user {}: {}", userId, e.getMessage());
            throw new MercadoPagoLookupException("Erro ao processar checkout. Tente novamente.", e);
        }
    }

    private void abandonPreviousCheckout(Subscription subscription) {
        if (subscription.getPendingCheckout() == null) return;
        try {
            preapprovalCanceller.cancel(subscription.getPendingCheckout().getPreapprovalId());
        } catch (MercadoPagoLookupException e) {
            log.warn("[Subscription] Previous checkout not cancelled: {}", e.getMessage());
        }
    }
}

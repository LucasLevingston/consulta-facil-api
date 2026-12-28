package com.consultafacil.application.service.subscription;

import com.consultafacil.api.dto.coupon.CouponValidationResponseDTO;
import com.consultafacil.api.dto.subscription.CheckoutResponseDTO;
import com.consultafacil.application.port.in.subscription.CreateCheckoutUseCase;
import com.consultafacil.application.port.in.coupon.ValidateCouponUseCase;
import com.consultafacil.core.config.MercadoPagoConfig;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.MercadoPagoLookupException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.PendingCheckout;
import com.consultafacil.domain.entity.Plan;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.port.out.plan.PlanRepositoryPort;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import com.mercadopago.client.preapproval.PreApprovalAutoRecurringCreateRequest;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.client.preapproval.PreapprovalCreateRequest;
import com.mercadopago.resources.preapproval.Preapproval;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
            finalPrice = coupon.getFinalPrice();
            couponId = coupon.getCouponId();
            discountApplied = coupon.getDiscountAmount();
        }

        try {
            PreApprovalAutoRecurringCreateRequest autoRecurring = PreApprovalAutoRecurringCreateRequest.builder()
                    .currencyId("BRL")
                    .transactionAmount(finalPrice)
                    .frequency(plan.getFrequency())
                    .frequencyType(plan.getFrequencyType())
                    .startDate(OffsetDateTime.now().plusSeconds(30))
                    .build();

            PreapprovalCreateRequest request = PreapprovalCreateRequest.builder()
                    .payerEmail(user.getEmail())
                    .reason(plan.getName())
                    .externalReference(userId + "|" + planId)
                    .backUrl(mpConfig.getSuccessUrl() + "?planId=" + planId)
                    .autoRecurring(autoRecurring)
                    .build();

            Preapproval preapproval = new PreapprovalClient().create(request);

            Subscription subscription = subscriptionRepository.findByUserId(userId)
                    .orElse(Subscription.builder().user(user).build());
            abandonPreviousCheckout(subscription);
            subscription.startCheckout(PendingCheckout.builder()
                    .planId(planId)
                    .preapprovalId(preapproval.getId())
                    .couponId(couponId)
                    .discountApplied(discountApplied)
                    .referralSlug(referralSlug != null && !referralSlug.isBlank()
                            ? referralSlug.trim().toUpperCase() : null)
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

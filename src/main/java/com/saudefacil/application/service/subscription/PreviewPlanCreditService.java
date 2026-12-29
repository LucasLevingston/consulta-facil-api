package com.saudefacil.application.service.subscription;

import com.saudefacil.api.dto.subscription.PlanCreditPreviewDTO;
import com.saudefacil.application.port.in.coupon.ValidateCouponUseCase;
import com.saudefacil.application.port.in.subscription.PreviewPlanCreditUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.PlanCredit;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PreviewPlanCreditService implements PreviewPlanCreditUseCase {

    private final PlanRepositoryPort planRepository;
    private final SubscriptionRepositoryPort subscriptionRepository;
    private final ValidateCouponUseCase validateCouponUseCase;

    @Override
    public PlanCreditPreviewDTO execute(String userId, String requestedPlan, String couponCode) {
        Plan plan = planRepository.findBySlug(requestedPlan)
                .or(() -> planRepository.findById(requestedPlan))
                .orElseThrow(() -> new ResourceNotFoundException("Plan", requestedPlan));
        BigDecimal price = couponCode == null || couponCode.isBlank() ? plan.getPrice()
                : validateCouponUseCase.execute(couponCode, userId, plan.getSlug(), plan.getPrice()).getFinalPrice();
        LocalDateTime now = LocalDateTime.now();

        return subscriptionRepository.findByUserId(userId)
                .flatMap(subscription -> PlanCredit.of(subscription, price, plan.durationDays(), now))
                .map(credit -> new PlanCreditPreviewDTO(credit.value().setScale(2, RoundingMode.HALF_UP),
                        credit.days(now), credit.firstChargeAt(now)))
                .orElse(new PlanCreditPreviewDTO(BigDecimal.ZERO, 0, null));
    }
}

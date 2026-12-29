package com.saudefacil.application.service.subscription;

import com.saudefacil.api.dto.coupon.CouponValidationResponseDTO;
import com.saudefacil.api.dto.subscription.PlanCreditPreviewDTO;
import com.saudefacil.application.port.in.coupon.ValidateCouponUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PaidPeriod;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreviewPlanCreditServiceTest {

    @Mock PlanRepositoryPort planRepository;
    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock ValidateCouponUseCase validateCouponUseCase;

    @InjectMocks PreviewPlanCreditService service;

    private final Plan plan = Plan.builder()
            .slug("monthly").price(new BigDecimal("100.00")).billingPeriod(BillingPeriod.MONTHLY).build();

    private void subscriberWithHalfAMonthLeft() {
        LocalDateTime now = LocalDateTime.now();
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));
        when(subscriptionRepository.findByUserId("u-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE)
                .paidPeriod(new PaidPeriod(new BigDecimal("100.00"), now.minusDays(15), now.plusDays(15)))
                .build()));
    }

    @Test
    void showsValueDaysAndFirstChargeDate() {
        subscriberWithHalfAMonthLeft();

        PlanCreditPreviewDTO preview = service.execute("u-1", "monthly", null);

        assertThat(preview.creditValue()).isEqualByComparingTo("50.00");
        assertThat(preview.creditDays()).isBetween(15L, 16L);
        assertThat(preview.firstChargeAt()).isAfter(LocalDateTime.now().plusDays(14));
    }

    @Test
    void usesThePriceWithCoupon() {
        subscriberWithHalfAMonthLeft();
        when(validateCouponUseCase.execute("HALF", "u-1", "monthly", plan.getPrice()))
                .thenReturn(CouponValidationResponseDTO.builder().finalPrice(new BigDecimal("50.00")).build());

        assertThat(service.execute("u-1", "monthly", "HALF").creditDays()).isBetween(30L, 31L);
    }

    @Test
    void noSubscription_hasNoCredit() {
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));
        when(subscriptionRepository.findByUserId("u-1")).thenReturn(Optional.empty());

        PlanCreditPreviewDTO preview = service.execute("u-1", "monthly", " ");

        assertThat(preview.creditDays()).isZero();
        assertThat(preview.firstChargeAt()).isNull();
    }

    @Test
    void unknownPlan_isNotFound() {
        assertThatThrownBy(() -> service.execute("u-1", "nope", null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

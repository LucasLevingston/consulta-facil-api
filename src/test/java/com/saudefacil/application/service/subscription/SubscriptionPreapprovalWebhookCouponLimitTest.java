package com.saudefacil.application.service.subscription;

import com.saudefacil.application.port.in.coupon.RecordCouponUseUseCase;
import com.saudefacil.domain.entity.Coupon;
import com.saudefacil.domain.entity.PendingCheckout;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.PlanStatus;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.coupon.CouponRepositoryPort;
import com.saudefacil.domain.port.out.coupon.CouponUsageRepositoryPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.resources.preapproval.Preapproval;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The coupon limits are checked again when the payment is authorized, not only at checkout. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionPreapprovalWebhookCouponLimitTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock RecordCouponUseUseCase couponUseCase;
    @Mock SubscriptionSellerSaleLinker sellerSaleLinker;
    @Mock SubscriptionPreapprovalCanceller preapprovalCanceller;
    @Mock CouponRepositoryPort couponRepository;
    @Mock CouponUsageRepositoryPort couponUsageRepository;

    @InjectMocks SubscriptionPreapprovalWebhookHandler handler;

    User user;
    Plan plan;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id("u-1").email("joao@email.com").name("João Silva")
                .password("x").role(UserRole.PROFESSIONAL).build();
        plan = Plan.builder()
                .id("plan-1").slug("monthly").name("Pro Mensal")
                .price(new BigDecimal("149.90")).tier("PRO")
                .billingPeriod(BillingPeriod.MONTHLY)
                .frequency(1).frequencyType("months")
                .status(PlanStatus.ACTIVE).displayOrder(1)
                .build();
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));
    }

    private Coupon coupon(Integer maxUses, int currentUses, int maxUsesPerUser) {
        return Coupon.builder().id("coupon-1").code("PROMO").maxUses(maxUses)
                .currentUses(currentUses).maxUsesPerUser(maxUsesPerUser).build();
    }

    /** Stubs the MercadoPago lookup so the preapproval reads as authorized. */
    private MockedConstruction<PreapprovalClient> authorizedIn(String preapprovalId) {
        return mockConstruction(PreapprovalClient.class, (client, ctx) -> {
            Preapproval preapproval = mock(Preapproval.class);
            when(preapproval.getStatus()).thenReturn("authorized");
            when(client.get(preapprovalId)).thenReturn(preapproval);
        });
    }

    @Test
    void authorizedWithCouponSpentSinceCheckout_isCancelledAndNotActivated() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-1").user(user).planId("monthly")
                .mpPreapprovalId("pa-full").status(SubscriptionStatus.PENDING)
                .couponId("coupon-1").discountApplied(new BigDecimal("20.00"))
                .build();
        when(subscriptionRepository.findByMpPreapprovalId("pa-full")).thenReturn(Optional.of(sub));
        when(couponRepository.findById("coupon-1")).thenReturn(Optional.of(coupon(3, 3, 1)));

        try (MockedConstruction<PreapprovalClient> ignored = authorizedIn("pa-full")) {
            handler.execute("pa-full");
        }

        verify(preapprovalCanceller).cancel("pa-full");
        verify(couponUseCase, never()).execute(anyString(), anyString(), anyString(), any());
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void authorizedWhenUserAlreadyUsedTheCouponMaxTimes_isCancelledAndNotActivated() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-2").user(user).planId("monthly")
                .mpPreapprovalId("pa-peruser").status(SubscriptionStatus.PENDING)
                .couponId("coupon-1").discountApplied(new BigDecimal("20.00"))
                .build();
        when(subscriptionRepository.findByMpPreapprovalId("pa-peruser")).thenReturn(Optional.of(sub));
        when(couponRepository.findById("coupon-1")).thenReturn(Optional.of(coupon(null, 0, 1)));
        when(couponUsageRepository.countByUserIdAndCouponId("u-1", "coupon-1")).thenReturn(1L);

        try (MockedConstruction<PreapprovalClient> ignored = authorizedIn("pa-peruser")) {
            handler.execute("pa-peruser");
        }

        verify(preapprovalCanceller).cancel("pa-peruser");
        verify(couponUseCase, never()).execute(anyString(), anyString(), anyString(), any());
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void authorizedWithCouponStillAvailable_activatesAndRecordsUse() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-3").user(user).planId("monthly")
                .mpPreapprovalId("pa-ok").status(SubscriptionStatus.PENDING)
                .couponId("coupon-1").discountApplied(new BigDecimal("20.00"))
                .build();
        when(subscriptionRepository.findByMpPreapprovalId("pa-ok")).thenReturn(Optional.of(sub));
        when(couponRepository.findById("coupon-1")).thenReturn(Optional.of(coupon(3, 1, 1)));
        when(couponUsageRepository.countByUserIdAndCouponId("u-1", "coupon-1")).thenReturn(0L);

        try (MockedConstruction<PreapprovalClient> ignored = authorizedIn("pa-ok")) {
            handler.execute("pa-ok");
        }

        verify(preapprovalCanceller, never()).cancel(anyString());
        verify(couponUseCase).execute("coupon-1", "u-1", "sub-3", new BigDecimal("20.00"));
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void authorizedPendingCheckoutWithSpentCoupon_discardsCheckoutAndKeepsCurrentPlan() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-4").user(user).planId("old-plan")
                .mpPreapprovalId("pa-old").status(SubscriptionStatus.ACTIVE)
                .build();
        sub.setPendingCheckout(PendingCheckout.builder()
                .planId("monthly").preapprovalId("pa-new")
                .couponId("coupon-1").discountApplied(new BigDecimal("20.00"))
                .build());
        when(subscriptionRepository.findByMpPreapprovalId("pa-new")).thenReturn(Optional.of(sub));
        when(couponRepository.findById("coupon-1")).thenReturn(Optional.of(coupon(2, 2, 1)));

        try (MockedConstruction<PreapprovalClient> ignored = authorizedIn("pa-new")) {
            handler.execute("pa-new");
        }

        verify(preapprovalCanceller).cancel("pa-new");
        verify(preapprovalCanceller, never()).cancel("pa-old");
        verify(couponUseCase, never()).execute(anyString(), anyString(), anyString(), any());
        assertThat(sub.getPendingCheckout()).isNull();
        assertThat(sub.getPlanId()).isEqualTo("old-plan");
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
    }
}

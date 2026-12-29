package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.PaidPeriod;
import com.saudefacil.application.port.in.coupon.RecordCouponUseUseCase;
import com.saudefacil.domain.entity.PendingCheckout;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.mercadopago.client.preapproval.PreapprovalClient;
import com.mercadopago.resources.preapproval.Preapproval;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionPreapprovalWebhookPlanChangeTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock RecordCouponUseUseCase couponUseCase;
    @Mock SubscriptionSellerSaleLinker sellerSaleLinker;
    @Mock SubscriptionPreapprovalCanceller preapprovalCanceller;

    @InjectMocks SubscriptionPreapprovalWebhookHandler handler;

    User user = User.builder().id("u-1").build();
    Plan plan = Plan.builder()
            .slug("monthly").tier("PRO").price(new BigDecimal("149.90"))
            .billingPeriod(BillingPeriod.MONTHLY)
            .build();

    @BeforeEach
    void setUp() {
        when(subscriptionRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    private void receive(String preapprovalId, String status) {
        Preapproval preapproval = mock(Preapproval.class);
        when(preapproval.getStatus()).thenReturn(status);
        try (var mp = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> when(client.get(preapprovalId)).thenReturn(preapproval))) {
            handler.execute(preapprovalId);
        }
    }

    private Subscription changingPlan() {
        Subscription sub = Subscription.builder()
                .id("sub-8").user(user).planId("starter")
                .mpPreapprovalId("pa-old")
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(3))
                .pendingCheckout(PendingCheckout.builder().planId("monthly").preapprovalId("pa-new").build())
                .build();
        when(subscriptionRepository.findByPendingPreapprovalId("pa-new")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));
        return sub;
    }

    @Test
    void authorizedPlanChange_cancelsOldPreapprovalAndSetsPlanAndExpiry() {
        Subscription sub = changingPlan();

        receive("pa-new", "authorized");

        verify(preapprovalCanceller).cancel("pa-old");
        assertThat(sub.getPlanId()).isEqualTo("monthly");
        assertThat(sub.getMpPreapprovalId()).isEqualTo("pa-new");
        assertThat(sub.getPlan()).isEqualTo(SubscriptionPlan.PROFESSIONAL);
        assertThat(sub.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(29));
        assertThat(sub.getTrialEndsAt()).isNull();
        assertThat(sub.getPendingCheckout()).isNull();
    }

    @Test
    void abandonedCheckout_keepsTheCurrentSubscription() {
        Subscription sub = changingPlan();

        receive("pa-new", "cancelled");

        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(sub.getPlanId()).isEqualTo("starter");
        assertThat(sub.getPendingCheckout()).isNull();
    }

    @Test
    void cancellationNoticeForAClosedAccount_keepsItsRecords() {
        Subscription sub = changingPlan();
        sub.setUser(User.builder().id("u-2").deletedAt(LocalDateTime.now()).build());

        receive("pa-new", "cancelled");

        assertThat(sub.getPendingCheckout()).isNotNull();
    }

    @Test
    void abandonedFirstCheckout_cancelsThePendingSubscription() {
        Subscription sub = changingPlan();
        sub.setStatus(SubscriptionStatus.PENDING);

        receive("pa-new", "cancelled");

        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void cancelledWithPaidPeriodLeft_keepsAccessUntilExpiry_thenResumes() {
        Subscription sub = Subscription.builder()
                .id("sub-9").user(user).planId("monthly")
                .mpPreapprovalId("pa-paid")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().plusDays(5))
                .build();
        when(subscriptionRepository.findByMpPreapprovalId("pa-paid")).thenReturn(Optional.of(sub));

        receive("pa-paid", "paused");
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(sub.isCancelAtPeriodEnd()).isTrue();

        receive("pa-paid", "authorized");
        assertThat(sub.isCancelAtPeriodEnd()).isFalse();
    }

    private Subscription resubscribing(LocalDateTime expiresAt) {
        Subscription sub = Subscription.builder()
                .id("sub-10").user(user).planId("monthly")
                .mpPreapprovalId("pa-old").mpPaymentId("123456")
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(true)
                .expiresAt(expiresAt)
                .pendingCheckout(PendingCheckout.builder().planId("monthly").preapprovalId("pa-new").build())
                .build();
        when(subscriptionRepository.findByPendingPreapprovalId("pa-new")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));
        return sub;
    }

    @Test
    void resubscribingTheSamePlan_keepsTheDaysAlreadyPaid() {
        LocalDateTime paidUntil = LocalDateTime.now().plusDays(45);
        Subscription sub = resubscribing(paidUntil);

        receive("pa-new", "authorized");

        assertThat(sub.getExpiresAt()).isEqualTo(paidUntil);
        // Not marked as "first charge to come": the new charge adds a period to the current one.
        assertThat(sub.getMpPaymentId()).isEqualTo("123456");
        assertThat(sub.getMpPreapprovalId()).isEqualTo("pa-new");
        assertThat(sub.isCancelAtPeriodEnd()).isFalse();
    }

    @Test
    void resubscribingAfterThePeriodEnded_startsANewPeriod() {
        Subscription sub = resubscribing(LocalDateTime.now().minusDays(1));

        receive("pa-new", "authorized");

        assertThat(sub.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(29));
        assertThat(sub.getMpPaymentId()).isEqualTo("pa-new");
    }

    @Test
    void canceledSpelledAsInTheApiReference_abandonsTheCheckout() {
        Subscription sub = changingPlan();

        receive("pa-new", "canceled");

        assertThat(sub.getPendingCheckout()).isNull();
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void resubscribingBeforeAnyCharge_doesNotStackAnUnpaidPeriod() {
        Subscription sub = resubscribing(LocalDateTime.now().plusDays(20));
        sub.setMpPaymentId("pa-old");

        receive("pa-new", "authorized");

        // Still marked as "first charge to come": that charge pays for this period.
        assertThat(sub.getMpPaymentId()).isEqualTo("pa-new");
        assertThat(sub.getExpiresAt()).isBetween(
                LocalDateTime.now().plusDays(29), LocalDateTime.now().plusDays(31));
    }

    private Subscription changingPlanWithCredit(LocalDateTime creditAt) {
        LocalDateTime now = LocalDateTime.now();
        Subscription sub = changingPlan();
        sub.setMpPaymentId("123456");
        sub.setTrialEndsAt(null);
        sub.setExpiresAt(now.plusDays(15));
        sub.setPaidPeriod(new PaidPeriod(new BigDecimal("599.60"), now.minusDays(15), now.plusDays(15)));
        sub.getPendingCheckout().setCreditAt(creditAt);
        sub.getPendingCheckout().setFirstChargeAt(now.plusDays(60));
        return sub;
    }

    @Test
    void authorizedPlanChange_convertsTheUnusedValue_andTheFirstChargeAddsOnTop() {
        Subscription sub = changingPlanWithCredit(LocalDateTime.now());

        receive("pa-new", "authorized");

        verify(preapprovalCanceller).cancel("pa-old");
        assertThat(sub.getPlanId()).isEqualTo("monthly");
        // About 299.80 unused is 60 days of a 149.90 month.
        assertThat(sub.getExpiresAt()).isBetween(LocalDateTime.now().plusDays(59), LocalDateTime.now().plusDays(61));
        assertThat(sub.getPaidPeriod().getValue()).isBetween(new BigDecimal("299.70"), new BigDecimal("299.80"));
        assertThat(sub.getMpPaymentId()).isEqualTo("123456");
    }

    @Test
    void authorizedPlanChange_neverEndsBeforeTheFirstCharge() {
        Subscription sub = changingPlanWithCredit(LocalDateTime.now());
        LocalDateTime firstCharge = LocalDateTime.now().plusDays(70);
        sub.getPendingCheckout().setFirstChargeAt(firstCharge);

        receive("pa-new", "authorized");

        assertThat(sub.getExpiresAt()).isEqualTo(firstCharge);
    }

    @Test
    void checkoutAuthorizedADayLate_isDiscarded_andTheCurrentPlanStays() {
        Subscription sub = changingPlanWithCredit(LocalDateTime.now().minusHours(25));

        receive("pa-new", "authorized");

        verify(preapprovalCanceller).cancel("pa-new");
        assertThat(sub.getPlanId()).isEqualTo("starter");
        assertThat(sub.getMpPreapprovalId()).isEqualTo("pa-old");
        assertThat(sub.getPendingCheckout()).isNull();
    }

    @Test
    void authorizedWithoutPaidValue_leavesNothingToCredit() {
        Subscription sub = changingPlan();

        receive("pa-new", "authorized");

        assertThat(sub.getPaidPeriod()).isNull();
    }
}

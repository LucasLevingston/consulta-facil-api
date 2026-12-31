package com.saudefacil.application.service.subscription;

import com.saudefacil.application.port.in.coupon.RecordCouponUseUseCase;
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
import static org.mockito.Mockito.*;

/**
 * Covers the activate() branch of SubscriptionPreapprovalWebhookHandler by
 * intercepting the internal {@code new PreapprovalClient()} instantiation
 * with Mockito's mockConstruction API.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionPreapprovalWebhookActivateTest {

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
    }

    @Test
    void execute_authorizedStatus_pendingSubscription_activatesAndSaves() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-1").user(user).planId("monthly")
                .mpPreapprovalId("pa-auth")
                .status(SubscriptionStatus.PENDING)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-auth")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-auth")).thenReturn(preapproval);
                })) {

            handler.execute("pa-auth");

            assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            verify(subscriptionRepository).save(sub);
            verify(sellerSaleLinker).createSellerSaleIfPresent(sub);
        }
    }

    @Test
    void execute_authorizedStatus_alreadyActive_doesNotActivateAgain() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-2").user(user).planId("monthly")
                .mpPreapprovalId("pa-already-active")
                .status(SubscriptionStatus.ACTIVE)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-already-active")).thenReturn(Optional.of(sub));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-already-active")).thenReturn(preapproval);
                })) {

            handler.execute("pa-already-active");

            assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            verify(subscriptionRepository, never()).save(any());
        }
    }

    @Test
    void execute_cancelledStatus_setsSubscriptionCancelled() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-3").user(user).planId("monthly")
                .mpPreapprovalId("pa-cancel")
                .status(SubscriptionStatus.ACTIVE)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-cancel")).thenReturn(Optional.of(sub));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("cancelled");
                    when(client.get("pa-cancel")).thenReturn(preapproval);
                })) {

            handler.execute("pa-cancel");

            assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
            verify(subscriptionRepository).save(sub);
            verify(sellerSaleLinker, never()).createSellerSaleIfPresent(any());
        }
    }

    @Test
    void execute_pausedStatus_setsSubscriptionCancelled() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-4").user(user).planId("monthly")
                .mpPreapprovalId("pa-paused")
                .status(SubscriptionStatus.ACTIVE)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-paused")).thenReturn(Optional.of(sub));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("paused");
                    when(client.get("pa-paused")).thenReturn(preapproval);
                })) {

            handler.execute("pa-paused");

            assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
            verify(subscriptionRepository).save(sub);
        }
    }

    @Test
    void execute_authorizedStatus_withDiscount_recordsCouponUse() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-5").user(user).planId("monthly")
                .mpPreapprovalId("pa-discount")
                .status(SubscriptionStatus.PENDING)
                .couponId("coupon-20")
                .discountApplied(new BigDecimal("20.00"))
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-discount")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-discount")).thenReturn(preapproval);
                })) {

            handler.execute("pa-discount");

            verify(couponUseCase).execute(eq("coupon-20"), eq("u-1"), eq("sub-5"), eq(new BigDecimal("20.00")));
        }
    }

    @Test
    void execute_authorizedStatus_noDiscount_recordsNoCouponUse() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-6").user(user).planId("monthly")
                .mpPreapprovalId("pa-nodiscount")
                .status(SubscriptionStatus.PENDING)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-nodiscount")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(plan));

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-nodiscount")).thenReturn(preapproval);
                })) {

            handler.execute("pa-nodiscount");

            verify(couponUseCase, never()).execute(anyString(), anyString(), anyString(), any());
        }
    }

    @Test
    void execute_subscriptionNotInDb_doesNotSave() throws Exception {
        when(subscriptionRepository.findByMpPreapprovalId("pa-not-found")).thenReturn(Optional.empty());

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-not-found")).thenReturn(preapproval);
                })) {

            handler.execute("pa-not-found");

            verify(subscriptionRepository, never()).save(any());
            verify(sellerSaleLinker, never()).createSellerSaleIfPresent(any());
        }
    }

    @Test
    void execute_planNotFound_stillActivates() throws Exception {
        Subscription sub = Subscription.builder()
                .id("sub-7").user(user).planId("unknown-plan")
                .mpPreapprovalId("pa-noplan")
                .status(SubscriptionStatus.PENDING)
                .build();

        when(subscriptionRepository.findByMpPreapprovalId("pa-noplan")).thenReturn(Optional.of(sub));
        when(planRepository.findBySlug("unknown-plan")).thenReturn(Optional.empty());

        try (MockedConstruction<PreapprovalClient> mockedClient = mockConstruction(PreapprovalClient.class,
                (client, ctx) -> {
                    Preapproval preapproval = mock(Preapproval.class);
                    when(preapproval.getStatus()).thenReturn("authorized");
                    when(client.get("pa-noplan")).thenReturn(preapproval);
                })) {

            handler.execute("pa-noplan");

            assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        }
    }
}

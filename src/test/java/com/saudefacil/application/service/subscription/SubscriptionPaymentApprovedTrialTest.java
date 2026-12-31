package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.PlanStatus;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionPaymentRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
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
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

/** A one-off payment made during the trial must end the trial date, so the paid plan is what applies. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionPaymentApprovedTrialTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock SubscriptionPaymentRepositoryPort subscriptionPaymentRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock SubscriptionPaymentRecorder paymentRecorder;
    @Mock SubscriptionRenewalNotifier renewalNotifier;

    @InjectMocks SubscriptionPaymentApprovedHandler handler;

    Subscription trialRow;
    Plan proPlan;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("u-1").email("ana@email.com").name("Ana").password("x")
                .role(UserRole.PROFESSIONAL).build();
        trialRow = Subscription.builder().id("sub-1").user(user).planId("free")
                .plan(SubscriptionPlan.FREE).status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(7)).build();
        proPlan = Plan.builder().id("plan-pro").slug("pro").name("Pro").tier("PRO")
                .price(new BigDecimal("149.90")).billingPeriod(BillingPeriod.MONTHLY)
                .frequency(1).frequencyType("months").status(PlanStatus.ACTIVE).displayOrder(3).build();
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(planRepository.findBySlug("pro")).thenReturn(Optional.of(proPlan));
        when(subscriptionRepository.findByUserId("u-1")).thenReturn(Optional.of(trialRow));
    }

    private MockedConstruction<PaymentClient> mercadoPagoApproves(String externalReference) {
        Payment payment = mock(Payment.class);
        when(payment.getStatus()).thenReturn("approved");
        when(payment.getExternalReference()).thenReturn(externalReference);
        return mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(payment));
    }

    @Test
    void approvedOneOffPaymentDuringTrial_clearsTrialDate() {
        try (var mp = mercadoPagoApproves("u-1|pro")) {
            handler.execute("2001");
        }

        assertThat(trialRow.getTrialEndsAt()).isNull();
        assertThat(trialRow.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(trialRow.getPlan()).isEqualTo(SubscriptionPlan.PROFESSIONAL);
        assertThat(trialRow.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(25));
    }

    @Test
    void approvedOneOffPaymentDuringTrial_isNotDowngradedByTheTrialScheduler() {
        try (var mp = mercadoPagoApproves("u-1|pro")) {
            handler.execute("2001");
        }

        // The scheduler selects trials by trialEndsAt; once it is cleared, the paid row no longer matches.
        assertThat(trialRow.getTrialEndsAt()).isNull();
        assertThat(trialRow.hasUnexpiredPaidPeriod(LocalDateTime.now())).isTrue();
    }
}

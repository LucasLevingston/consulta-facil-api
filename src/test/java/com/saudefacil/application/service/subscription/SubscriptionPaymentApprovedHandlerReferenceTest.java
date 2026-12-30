package com.saudefacil.application.service.subscription;

import com.saudefacil.core.exception.MercadoPagoLookupException;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.entity.PaidPeriod;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.PlanStatus;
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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionPaymentApprovedHandlerReferenceTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock SubscriptionPaymentRepositoryPort subscriptionPaymentRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock SubscriptionPaymentRecorder paymentRecorder;
    @Mock SubscriptionRenewalNotifier renewalNotifier;

    @InjectMocks SubscriptionPaymentApprovedHandler handler;

    User user;
    Subscription subscription;
    Plan monthlyPlan;

    @BeforeEach
    void setUp() {
        user = User.builder().id("u-1").email("joao@email.com").name("João Silva").password("x").role(UserRole.PROFESSIONAL).build();
        subscription = Subscription.builder().id("sub-1").user(user).planId("monthly").status(SubscriptionStatus.ACTIVE).expiresAt(LocalDateTime.now().plusDays(30)).build();
        monthlyPlan = Plan.builder()
                .id("plan-pro-m").slug("monthly").name("Pro Mensal")
                .price(new BigDecimal("149.90")).tier("PRO")
                .billingPeriod(BillingPeriod.MONTHLY)
                .frequency(1).frequencyType("months")
                .status(PlanStatus.ACTIVE).displayOrder(4)
                .build();
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(planRepository.findBySlug("monthly")).thenReturn(Optional.of(monthlyPlan));
        when(planRepository.findBySlug("unknown-plan")).thenReturn(Optional.empty());
    }

    /** Runs the handler with MercadoPago returning a payment with the given status and reference. */
    private MockedConstruction<PaymentClient> mercadoPagoReturns(String status, String externalReference) {
        Payment payment = mock(Payment.class);
        when(payment.getStatus()).thenReturn(status);
        when(payment.getExternalReference()).thenReturn(externalReference);
        return mockConstruction(PaymentClient.class,
                (client, ctx) -> when(client.get(anyLong())).thenReturn(payment));
    }

    @Test
    void referenceWithEmptyPlanPart_isIgnoredWithoutException() {
        try (var mp = mercadoPagoReturns("approved", "u-1|")) {
            assertThatCode(() -> handler.execute("1001")).doesNotThrowAnyException();
        }

        verify(subscriptionRepository, never()).save(any());
        verify(planRepository, never()).findBySlug(anyString());
    }

    @Test
    void referenceWithEmptyUserPart_isIgnoredWithoutException() {
        try (var mp = mercadoPagoReturns("approved", "|monthly")) {
            assertThatCode(() -> handler.execute("1001")).doesNotThrowAnyException();
        }

        verify(subscriptionRepository, never()).save(any());
        verifyNoInteractions(paymentRecorder, renewalNotifier);
    }

    @Test
    void referenceWithExtraSeparators_isIgnoredWithoutException() {
        try (var mp = mercadoPagoReturns("approved", "u-1|monthly|x")) {
            assertThatCode(() -> handler.execute("1001")).doesNotThrowAnyException();
        }

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void unknownPlan_isLoggedAsError() {
        when(subscriptionRepository.findByUserId("u-1")).thenReturn(Optional.of(subscription));
        Logger logger = (Logger) LoggerFactory.getLogger(SubscriptionPaymentApprovedHandler.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try (var mp = mercadoPagoReturns("approved", "u-1|unknown-plan")) {
            handler.execute("1001");
        } finally {
            logger.detachAppender(appender);
        }

        assertThat(appender.list).anyMatch(event -> event.getLevel() == Level.ERROR
                && event.getFormattedMessage().contains("unknown-plan"));
    }
}

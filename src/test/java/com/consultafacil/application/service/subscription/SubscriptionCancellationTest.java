package com.consultafacil.application.service.subscription;

import com.consultafacil.domain.entity.PendingCheckout;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.enums.SubscriptionStatus;
import com.consultafacil.domain.exception.InvalidStateException;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SubscriptionCancellationTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock SubscriptionPreapprovalCanceller preapprovalCanceller;

    @InjectMocks SubscriptionCancellation cancellation;

    @Test
    void paidSubscription_stopsChargesAndKeepsAccessUntilExpiry() {
        Subscription sub = Subscription.builder()
                .status(SubscriptionStatus.ACTIVE)
                .mpPreapprovalId("pa-1")
                .expiresAt(LocalDateTime.now().plusDays(10))
                .pendingCheckout(PendingCheckout.builder().preapprovalId("pa-2").build())
                .build();

        cancellation.cancel(sub);

        verify(preapprovalCanceller).cancel("pa-1");
        verify(preapprovalCanceller).cancel("pa-2");
        verify(subscriptionRepository).save(sub);
        assertThat(sub.isCancelAtPeriodEnd()).isTrue();
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(sub.getPendingCheckout()).isNull();
    }

    @Test
    void pendingSubscription_isCancelledAtOnce() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.PENDING).build();

        cancellation.cancel(sub);

        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void recurringSubscriptionWithoutExpiry_isCancelledAtOnce() {
        Subscription sub = Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).mpPreapprovalId("pa-1").build();

        cancellation.cancel(sub);

        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void alreadyCancelledOrExpired_throws() {
        for (SubscriptionStatus status : new SubscriptionStatus[]{
                SubscriptionStatus.CANCELLED, SubscriptionStatus.EXPIRED}) {
            Subscription sub = Subscription.builder().status(status).build();
            assertThatThrownBy(() -> cancellation.cancel(sub)).isInstanceOf(InvalidStateException.class);
        }
        verifyNoInteractions(preapprovalCanceller, subscriptionRepository);
    }
}

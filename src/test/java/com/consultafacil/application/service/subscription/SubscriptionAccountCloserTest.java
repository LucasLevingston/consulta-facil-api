package com.consultafacil.application.service.subscription;

import com.consultafacil.core.exception.MercadoPagoLookupException;
import com.consultafacil.domain.entity.PendingCheckout;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.enums.SubscriptionStatus;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionAccountCloserTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock SubscriptionPreapprovalCanceller preapprovalCanceller;

    @InjectMocks SubscriptionAccountCloser closer;

    private Subscription subscription() {
        Subscription sub = Subscription.builder()
                .id("sub-1").planId("pro").mpPreapprovalId("pa-current")
                .status(SubscriptionStatus.ACTIVE)
                .pendingCheckout(PendingCheckout.builder().planId("clinic").preapprovalId("pa-pending").build())
                .build();
        when(subscriptionRepository.findByUserId("u-1")).thenReturn(Optional.of(sub));
        return sub;
    }

    @Test
    void close_stopsEveryRecurringCharge() {
        Subscription sub = subscription();

        closer.close("u-1");

        verify(preapprovalCanceller).cancel("pa-current");
        verify(preapprovalCanceller).cancel("pa-pending");
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(sub.getPendingCheckout()).isNull();
        verify(subscriptionRepository).save(sub);
    }

    @Test
    void close_propagatesMercadoPagoFailures() {
        subscription();
        doThrow(new MercadoPagoLookupException("down", new RuntimeException()))
                .when(preapprovalCanceller).cancel("pa-current");

        assertThatThrownBy(() -> closer.close("u-1")).isInstanceOf(MercadoPagoLookupException.class);
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void close_withoutSubscription_doesNothing() {
        when(subscriptionRepository.findByUserId("u-2")).thenReturn(Optional.empty());

        closer.close("u-2");

        verifyNoInteractions(preapprovalCanceller);
    }
}

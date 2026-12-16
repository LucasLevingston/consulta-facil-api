package com.consultafacil.application.service.subscription;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.enums.SubscriptionPlan;
import com.consultafacil.domain.enums.SubscriptionStatus;
import com.consultafacil.domain.exception.InvalidStateException;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCancelSubscriptionServiceTest {

    @Mock
    private SubscriptionRepositoryPort subscriptionRepository;

    @InjectMocks
    private AdminCancelSubscriptionService adminCancelSubscriptionService;

    @Test
    void execute_success_setsCancelAtPeriodEnd() {
        Subscription sub = Subscription.builder()
                .id("sub1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .build();
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.of(sub));
        when(subscriptionRepository.save(any())).thenReturn(sub);

        adminCancelSubscriptionService.execute("sub1");

        assertTrue(sub.isCancelAtPeriodEnd());
        verify(subscriptionRepository).save(sub);
    }

    @Test
    void execute_notFound_throwsResourceNotFoundException() {
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> adminCancelSubscriptionService.execute("sub1"));
    }

    @Test
    void execute_alreadyCancelled_throwsInvalidStateException() {
        Subscription sub = Subscription.builder()
                .id("sub1")
                .plan(SubscriptionPlan.FREE)
                .status(SubscriptionStatus.CANCELLED)
                .build();
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.of(sub));

        assertThrows(InvalidStateException.class, () -> adminCancelSubscriptionService.execute("sub1"));
    }

    @Test
    void execute_alreadyExpired_throwsInvalidStateException() {
        Subscription sub = Subscription.builder()
                .id("sub1")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.EXPIRED)
                .build();
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.of(sub));

        assertThrows(InvalidStateException.class, () -> adminCancelSubscriptionService.execute("sub1"));
    }
}

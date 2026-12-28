package com.consultafacil.application.service.subscription;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCancelSubscriptionServiceTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock SubscriptionCancellation cancellation;

    @InjectMocks AdminCancelSubscriptionService adminCancelSubscriptionService;

    @Test
    void execute_delegatesToCancellation() {
        Subscription sub = Subscription.builder().id("sub1").build();
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.of(sub));

        adminCancelSubscriptionService.execute("sub1");

        verify(cancellation).cancel(sub);
    }

    @Test
    void execute_notFound_throws() {
        when(subscriptionRepository.findById("sub1")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> adminCancelSubscriptionService.execute("sub1"));
        verifyNoInteractions(cancellation);
    }
}

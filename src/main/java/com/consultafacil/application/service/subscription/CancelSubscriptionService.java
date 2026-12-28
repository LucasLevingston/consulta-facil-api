package com.consultafacil.application.service.subscription;

import com.consultafacil.application.port.in.subscription.CancelSubscriptionUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CancelSubscriptionService implements CancelSubscriptionUseCase {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final SubscriptionCancellation cancellation;

    @Override
    @Transactional
    public void execute(String userId) {
        Subscription subscription = subscriptionRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", userId));

        cancellation.cancel(subscription);
        log.info("[Subscription] Cancel at period end set for userId={}", userId);
    }
}

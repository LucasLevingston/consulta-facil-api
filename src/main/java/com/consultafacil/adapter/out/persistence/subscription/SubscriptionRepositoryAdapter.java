package com.consultafacil.adapter.out.persistence.subscription;

import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import com.consultafacil.domain.repository.subscription.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SubscriptionRepositoryAdapter implements SubscriptionRepositoryPort {

    private final SubscriptionRepository subscriptionRepository;

    @Override
    public Subscription save(Subscription subscription) {
        return subscriptionRepository.save(subscription);
    }

    @Override
    public Optional<Subscription> findByUserId(String userId) {
        return subscriptionRepository.findByUserId(userId);
    }

    @Override
    public Optional<Subscription> findByMpPreferenceId(String preferenceId) {
        return subscriptionRepository.findByMpPreferenceId(preferenceId);
    }

    @Override
    public Optional<Subscription> findByMpPaymentId(String paymentId) {
        return subscriptionRepository.findByMpPaymentId(paymentId);
    }

    @Override
    public Optional<Subscription> findByMpPreapprovalId(String mpPreapprovalId) {
        return subscriptionRepository.findByMpPreapprovalId(mpPreapprovalId);
    }

    @Override
    public Optional<Subscription> findByPendingPreapprovalId(String preapprovalId) {
        return subscriptionRepository.findByPendingCheckoutPreapprovalId(preapprovalId);
    }

    @Override
    public List<Subscription> findActiveExpiredBefore(LocalDateTime now) {
        return subscriptionRepository.findActiveExpiredBefore(now);
    }

    @Override
    public List<Subscription> findActiveExpiringBetween(LocalDateTime from, LocalDateTime to) {
        return subscriptionRepository.findActiveExpiringBetween(from, to);
    }

    @Override
    public List<Subscription> findExpiredTrialsBefore(LocalDateTime now) {
        return subscriptionRepository.findExpiredTrialsBefore(now);
    }

    @Override
    public List<Subscription> findAll() {
        return subscriptionRepository.findAll();
    }

    @Override
    public Optional<Subscription> findById(String id) {
        return subscriptionRepository.findById(id);
    }
}

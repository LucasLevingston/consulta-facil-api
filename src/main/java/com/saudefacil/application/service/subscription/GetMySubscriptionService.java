package com.saudefacil.application.service.subscription;

import com.saudefacil.api.dto.subscription.SubscriptionResponseDTO;
import com.saudefacil.application.port.in.subscription.GetMySubscriptionUseCase;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GetMySubscriptionService implements GetMySubscriptionUseCase {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final SubscriptionMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<SubscriptionResponseDTO> execute(String userId) {
        return subscriptionRepository.findByUserId(userId).map(mapper::toDTO);
    }
}

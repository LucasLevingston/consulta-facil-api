package com.saudefacil.adapter.out.persistence.billing;

import com.saudefacil.domain.entity.BillingSettings;
import com.saudefacil.domain.port.out.billing.BillingSettingsRepositoryPort;
import com.saudefacil.domain.repository.billing.BillingSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class BillingSettingsRepositoryAdapter implements BillingSettingsRepositoryPort {

    private final BillingSettingsRepository billingSettingsRepository;

    @Override
    public BillingSettings save(BillingSettings settings) { return billingSettingsRepository.save(settings); }

    @Override
    public Optional<BillingSettings> findFirst() {
        return billingSettingsRepository.findAll().stream().findFirst();
    }
}

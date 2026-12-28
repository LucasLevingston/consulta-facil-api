package com.saudefacil.domain.port.out.billing;

import com.saudefacil.domain.entity.BillingSettings;

import java.util.Optional;

public interface BillingSettingsRepositoryPort {
    BillingSettings save(BillingSettings settings);
    Optional<BillingSettings> findFirst();
}

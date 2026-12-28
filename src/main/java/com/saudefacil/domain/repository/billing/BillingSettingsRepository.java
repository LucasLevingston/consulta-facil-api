package com.saudefacil.domain.repository.billing;

import com.saudefacil.domain.entity.BillingSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingSettingsRepository extends JpaRepository<BillingSettings, String> {
}

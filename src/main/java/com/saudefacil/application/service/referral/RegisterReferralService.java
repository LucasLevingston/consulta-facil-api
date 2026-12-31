package com.saudefacil.application.service.referral;

import com.saudefacil.application.port.in.referral.RegisterReferralUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Referral;
import com.saudefacil.domain.entity.ReferralCode;
import com.saudefacil.domain.port.out.referral.ReferralCodeRepositoryPort;
import com.saudefacil.domain.port.out.referral.ReferralRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RegisterReferralService implements RegisterReferralUseCase {

    private final ReferralCodeRepositoryPort referralCodeRepository;
    private final ReferralRepositoryPort referralRepository;

    @Override
    @Transactional
    public void execute(String referredId, String code) {
        String normalised = code == null ? null : code.trim().toUpperCase(Locale.ROOT);
        ReferralCode referralCode = referralCodeRepository.findByCode(normalised)
                .orElseThrow(() -> new ResourceNotFoundException("ReferralCode", normalised));

        if (!referralCode.isActive()) {
            throw new BadRequestException("Código de indicação inativo");
        }
        if (referralCode.getUserId().equals(referredId)) {
            throw new BadRequestException("Auto-indicação não é permitida");
        }
        if (referralRepository.findByReferredId(referredId).isPresent()) {
            throw new DuplicateResourceException("Referral", "referredId", referredId);
        }

        referralRepository.save(Referral.builder()
                .referrerId(referralCode.getUserId())
                .referredId(referredId)
                .referralCodeId(referralCode.getId())
                .build());
    }
}

package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;
import com.saudefacil.application.port.in.referral.RegenerateReferralCodeUseCase;
import com.saudefacil.domain.port.out.referral.ReferralCodeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegenerateReferralCodeService implements RegenerateReferralCodeUseCase {

    private final ReferralCodeRepositoryPort referralCodeRepository;
    private final ReferralCodeGenerator codeGenerator;
    private final ReferralCodeMapper mapper;

    @Override
    @Transactional
    public ReferralCodeDTO execute(String userId) {
        referralCodeRepository.findByUserId(userId).ifPresent(existing -> {
            existing.setActive(false);
            referralCodeRepository.save(existing);
        });
        return mapper.toDTO(codeGenerator.generateAndSave(userId));
    }
}

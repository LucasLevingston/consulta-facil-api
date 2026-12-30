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

    /**
     * referral_codes.user_id is UNIQUE (V46), so the user's single row is reused:
     * its code is replaced and it is reactivated. Inserting a second row would violate
     * the constraint, and keeping the same id preserves referrals.referral_code_id.
     */
    @Override
    @Transactional
    public ReferralCodeDTO execute(String userId) {
        return referralCodeRepository.findByUserId(userId)
                .map(existing -> {
                    existing.setCode(codeGenerator.generateUniqueCode());
                    existing.setActive(true);
                    return mapper.toDTO(referralCodeRepository.save(existing));
                })
                .orElseGet(() -> mapper.toDTO(codeGenerator.generateAndSave(userId)));
    }
}

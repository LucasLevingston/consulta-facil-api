package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;
import com.saudefacil.application.port.in.referral.RegenerateReferralCodeUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegenerateReferralCodeService implements RegenerateReferralCodeUseCase {

    private final ReferralCodeGenerator codeGenerator;
    private final ReferralCodeMapper mapper;

    @Override
    @Transactional
    public ReferralCodeDTO execute(String userId) {
        return mapper.toDTO(codeGenerator.generateAndSave(userId));
    }
}

package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralCodeDTO;
import com.saudefacil.application.port.in.referral.GetOrCreateReferralCodeUseCase;
import com.saudefacil.domain.port.out.referral.ReferralCodeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetOrCreateReferralCodeService implements GetOrCreateReferralCodeUseCase {

    private final ReferralCodeRepositoryPort referralCodeRepository;
    private final ReferralCodeGenerator codeGenerator;
    private final ReferralCodeMapper mapper;

    @Override
    @Transactional
    public ReferralCodeDTO execute(String userId) {
        return referralCodeRepository.findByUserId(userId)
                .map(mapper::toDTO)
                .orElseGet(() -> mapper.toDTO(codeGenerator.generateAndSave(userId)));
    }
}

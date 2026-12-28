package com.saudefacil.application.service.referral;

import com.saudefacil.api.dto.billing.referral.ReferralDTO;
import com.saudefacil.application.port.in.referral.GetAllReferralsUseCase;
import com.saudefacil.domain.port.out.referral.ReferralRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetAllReferralsService implements GetAllReferralsUseCase {

    private final ReferralRepositoryPort referralRepository;
    private final ReferralMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ReferralDTO> execute() {
        return referralRepository.findAll().stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }
}

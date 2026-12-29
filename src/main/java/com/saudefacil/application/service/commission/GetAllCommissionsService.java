package com.saudefacil.application.service.commission;
import com.saudefacil.application.service.referral.ReferralCommissionMapper;

import com.saudefacil.api.dto.billing.commission.ReferralCommissionDTO;
import com.saudefacil.application.port.in.commission.GetAllCommissionsUseCase;
import com.saudefacil.domain.port.out.referral.ReferralCommissionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetAllCommissionsService implements GetAllCommissionsUseCase {

    private final ReferralCommissionRepositoryPort commissionRepository;
    private final ReferralCommissionMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ReferralCommissionDTO> execute() {
        return commissionRepository.findAll().stream()
                .map(mapper::toDTO)
                .collect(Collectors.toList());
    }
}

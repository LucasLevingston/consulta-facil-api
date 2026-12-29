package com.saudefacil.application.service.systemfee;

import com.saudefacil.api.dto.billing.systemfee.SystemFeeResponseDTO;
import com.saudefacil.application.port.in.systemfee.GetSystemFeeByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.systemfee.SystemFeeRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetSystemFeeByIdService implements GetSystemFeeByIdUseCase {

    private final SystemFeeRepositoryPort systemFeeRepository;
    private final SystemFeeMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public SystemFeeResponseDTO execute(String id) {
        return systemFeeRepository.findById(id)
                .map(mapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("SystemFee", id));
    }
}

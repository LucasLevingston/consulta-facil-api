package com.saudefacil.application.service.dependent;

import com.saudefacil.api.dto.dependent.DependentResponseDTO;
import com.saudefacil.application.port.in.dependent.ListDependentsByGuardianUseCase;
import com.saudefacil.domain.port.out.dependent.DependentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListDependentsByGuardianService implements ListDependentsByGuardianUseCase {

    private final DependentRepositoryPort dependentRepository;
    private final DependentMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<DependentResponseDTO> execute(String guardianUserId) {
        return dependentRepository.findByGuardianId(guardianUserId).stream()
                .map(mapper::toDTO)
                .toList();
    }
}

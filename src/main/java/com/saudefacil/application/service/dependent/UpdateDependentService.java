package com.saudefacil.application.service.dependent;

import com.saudefacil.api.dto.dependent.DependentResponseDTO;
import com.saudefacil.api.dto.dependent.UpdateDependentDTO;
import com.saudefacil.application.port.in.dependent.UpdateDependentUseCase;
import com.saudefacil.domain.entity.Dependent;
import com.saudefacil.domain.port.out.dependent.DependentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateDependentService implements UpdateDependentUseCase {

    private final DependentRepositoryPort dependentRepository;
    private final DependentAccessValidator accessValidator;
    private final DependentMapper mapper;

    @Override
    @Transactional
    public DependentResponseDTO execute(String dependentId, String guardianUserId, UpdateDependentDTO dto) {
        Dependent dependent = accessValidator.findOwnedDependent(dependentId, guardianUserId);
        if (dto.name() != null) dependent.setName(dto.name());
        if (dto.cpf() != null) dependent.setCpf(dto.cpf());
        if (dto.birthDate() != null) dependent.setBirthDate(dto.birthDate());
        if (dto.gender() != null) dependent.setGender(dto.gender());
        if (dto.relationship() != null) dependent.setRelationship(dto.relationship());
        return mapper.toDTO(dependentRepository.save(dependent));
    }
}

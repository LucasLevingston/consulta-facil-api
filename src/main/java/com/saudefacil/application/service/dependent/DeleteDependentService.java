package com.saudefacil.application.service.dependent;

import com.saudefacil.application.port.in.dependent.DeleteDependentUseCase;
import com.saudefacil.domain.entity.Dependent;
import com.saudefacil.domain.port.out.dependent.DependentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteDependentService implements DeleteDependentUseCase {

    private final DependentRepositoryPort dependentRepository;
    private final DependentAccessValidator accessValidator;

    @Override
    @Transactional
    public void execute(String dependentId, String guardianUserId) {
        Dependent dependent = accessValidator.findOwnedDependent(dependentId, guardianUserId);
        dependentRepository.delete(dependent);
    }
}

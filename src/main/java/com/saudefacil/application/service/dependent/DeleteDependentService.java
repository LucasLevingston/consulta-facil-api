package com.saudefacil.application.service.dependent;

import com.saudefacil.application.port.in.dependent.DeleteDependentUseCase;
import com.saudefacil.domain.entity.Dependent;
import com.saudefacil.domain.port.out.dependent.DependentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeleteDependentService implements DeleteDependentUseCase {

    private final DependentRepositoryPort dependentRepository;
    private final DependentAccessValidator accessValidator;

    @Override
    @Transactional
    public void execute(String dependentId, String guardianUserId) {
        Dependent dependent = accessValidator.findOwnedDependent(dependentId, guardianUserId);
        dependent.archive(LocalDateTime.now());
        dependentRepository.save(dependent);
    }
}

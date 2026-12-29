package com.saudefacil.application.service.examlab;

import com.saudefacil.api.dto.examlab.ExamLabResponseDTO;
import com.saudefacil.application.port.in.examlab.GetExamLabByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.examlab.ExamLabRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetExamLabByIdService implements GetExamLabByIdUseCase {

    private final ExamLabRepositoryPort examLabRepository;

    @Transactional(readOnly = true)
    @Override
    public ExamLabResponseDTO execute(String id) {
        return examLabRepository.findById(id)
                .map(CreateExamLabService::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("ExamLab", id));
    }
}

package com.saudefacil.application.port.in.examlab;

import com.saudefacil.api.dto.examlab.CreateExamLabDTO;
import com.saudefacil.api.dto.examlab.ExamLabResponseDTO;

public interface CreateExamLabUseCase {
    ExamLabResponseDTO execute(CreateExamLabDTO dto);
}

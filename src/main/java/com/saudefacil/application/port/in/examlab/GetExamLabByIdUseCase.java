package com.saudefacil.application.port.in.examlab;

import com.saudefacil.api.dto.examlab.ExamLabResponseDTO;

public interface GetExamLabByIdUseCase {
    ExamLabResponseDTO execute(String id);
}

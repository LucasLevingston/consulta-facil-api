package com.saudefacil.application.port.in.examlab;

import com.saudefacil.api.dto.examlab.ExamLabResponseDTO;

import java.util.List;

public interface GetExamLabsUseCase {
    List<ExamLabResponseDTO> execute();
}

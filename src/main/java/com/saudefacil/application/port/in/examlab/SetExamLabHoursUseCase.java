package com.saudefacil.application.port.in.examlab;

import com.saudefacil.api.dto.examlab.ExamLabHoursDTO;
import com.saudefacil.api.dto.examlab.ExamLabResponseDTO;

import java.util.List;

public interface SetExamLabHoursUseCase {
    ExamLabResponseDTO execute(String examLabId, List<ExamLabHoursDTO> hours);
}

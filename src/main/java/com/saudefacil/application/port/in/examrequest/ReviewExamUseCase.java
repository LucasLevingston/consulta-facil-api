package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import com.saudefacil.api.dto.exam.ReviewExamRequestDTO;

public interface ReviewExamUseCase {

    ExamRequestResponseDTO execute(String examId, String professionalUserId, ReviewExamRequestDTO dto);
}

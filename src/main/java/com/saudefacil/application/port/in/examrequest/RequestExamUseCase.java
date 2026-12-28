package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.exam.CreateExamRequestDTO;
import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;

public interface RequestExamUseCase {

    ExamRequestResponseDTO execute(String appointmentId, String professionalUserId, CreateExamRequestDTO dto);
}

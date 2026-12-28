package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import com.saudefacil.domain.enums.ExamRequestStatus;

import java.util.List;

public interface GetMyExamsUseCase {

    List<ExamRequestResponseDTO> execute(String userId, ExamRequestStatus status);
}

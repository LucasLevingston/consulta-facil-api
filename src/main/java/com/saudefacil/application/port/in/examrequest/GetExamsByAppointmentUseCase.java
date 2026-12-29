package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;

import java.util.List;

public interface GetExamsByAppointmentUseCase {

    List<ExamRequestResponseDTO> execute(String appointmentId, String authenticatedUserId);
}

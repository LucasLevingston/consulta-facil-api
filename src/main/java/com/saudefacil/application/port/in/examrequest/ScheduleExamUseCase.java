package com.saudefacil.application.port.in.examrequest;

import com.saudefacil.api.dto.examscheduling.ExamSchedulingResponseDTO;
import com.saudefacil.api.dto.examscheduling.ScheduleExamDTO;

public interface ScheduleExamUseCase {
    ExamSchedulingResponseDTO execute(String patientUserId, ScheduleExamDTO dto);
}

package com.saudefacil.application.port.in.examrequest;

public interface CancelExamSchedulingUseCase {
    void execute(String schedulingId, String userId);
}

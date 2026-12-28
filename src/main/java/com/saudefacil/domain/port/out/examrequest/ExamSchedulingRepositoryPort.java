package com.saudefacil.domain.port.out.examrequest;

import com.saudefacil.domain.entity.ExamScheduling;
import com.saudefacil.domain.enums.ExamSchedulingStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExamSchedulingRepositoryPort {

    ExamScheduling save(ExamScheduling scheduling);

    Optional<ExamScheduling> findById(String id);

    List<ExamScheduling> findByExamLabIdAndScheduledDate(String examLabId, LocalDate date);

    List<ExamScheduling> findByExamRequestId(String examRequestId);

    Optional<ExamScheduling> findByExamRequestIdAndStatus(String examRequestId, ExamSchedulingStatus status);
}

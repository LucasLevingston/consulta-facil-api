package com.saudefacil.domain.port.out.examrequest;

import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.enums.ExamRequestStatus;

import java.util.List;
import java.util.Optional;

public interface ExamRequestRepositoryPort {

    ExamRequest save(ExamRequest examRequest);

    Optional<ExamRequest> findById(String id);

    Optional<ExamRequest> findByIdForUpdate(String id);

    List<ExamRequest> findByAppointmentId(String appointmentId);

    List<ExamRequest> findByPatientId(String patientId);

    List<ExamRequest> findByPatientUserId(String userId);

    List<ExamRequest> findByPatientUserIdAndStatus(String userId, ExamRequestStatus status);

    List<ExamRequest> findByProfessionalUserId(String userId);

    List<ExamRequest> findByProfessionalUserIdAndStatus(String userId, ExamRequestStatus status);
}

package com.saudefacil.adapter.out.persistence.examrequest;

import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.repository.examrequest.ExamRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ExamRequestRepositoryAdapter implements ExamRequestRepositoryPort {

    private final ExamRequestRepository examRequestRepository;

    @Override
    public ExamRequest save(ExamRequest examRequest) {
        return examRequestRepository.save(examRequest);
    }

    @Override
    public Optional<ExamRequest> findById(String id) {
        return examRequestRepository.findById(id);
    }

    @Override
    public Optional<ExamRequest> findByIdForUpdate(String id) {
        return examRequestRepository.findByIdForUpdate(id);
    }

    @Override
    public List<ExamRequest> findByAppointmentId(String appointmentId) {
        return examRequestRepository.findByAppointmentId(appointmentId);
    }

    @Override
    public List<ExamRequest> findByPatientId(String patientId) {
        return examRequestRepository.findByPatientId(patientId);
    }

    @Override
    public List<ExamRequest> findByPatientUserId(String userId) {
        return examRequestRepository.findByPatient_User_Id(userId);
    }

    @Override
    public List<ExamRequest> findByPatientUserIdAndStatus(String userId, ExamRequestStatus status) {
        return examRequestRepository.findByPatient_User_IdAndStatus(userId, status);
    }

    @Override
    public List<ExamRequest> findByProfessionalUserId(String userId) {
        return examRequestRepository.findByProfessional_User_Id(userId);
    }

    @Override
    public List<ExamRequest> findByProfessionalUserIdAndStatus(String userId, ExamRequestStatus status) {
        return examRequestRepository.findByProfessional_User_IdAndStatus(userId, status);
    }
}

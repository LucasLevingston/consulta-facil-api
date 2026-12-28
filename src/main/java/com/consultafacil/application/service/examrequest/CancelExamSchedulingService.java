package com.consultafacil.application.service.examrequest;

import com.consultafacil.application.port.in.examrequest.CancelExamSchedulingUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ExamScheduling;
import com.consultafacil.domain.enums.ExamRequestStatus;
import com.consultafacil.domain.enums.ExamSchedulingStatus;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.examrequest.ExamSchedulingRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelExamSchedulingService implements CancelExamSchedulingUseCase {

    private final ExamSchedulingRepositoryPort examSchedulingRepository;
    private final ExamRequestRepositoryPort examRequestRepository;

    @Transactional
    @Override
    public void execute(String schedulingId, String userId) {
        ExamScheduling scheduling = examSchedulingRepository.findById(schedulingId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamScheduling", schedulingId));

        String patientUserId = scheduling.getExamRequest().getPatient().getUser().getId();
        if (!patientUserId.equals(userId)) {
            throw new BadRequestException("Scheduling does not belong to the authenticated user");
        }

        if (scheduling.getStatus() == ExamSchedulingStatus.CANCELLED) {
            throw new BadRequestException("Scheduling is already cancelled");
        }

        // Once a result was uploaded or reviewed, cancelling would send the request back to PENDING.
        if (scheduling.getExamRequest().getStatus() != ExamRequestStatus.SCHEDULED) {
            throw new BadRequestException("Only scheduled exams can be cancelled");
        }

        scheduling.setStatus(ExamSchedulingStatus.CANCELLED);
        examSchedulingRepository.save(scheduling);

        var examRequest = scheduling.getExamRequest();
        examRequest.setStatus(ExamRequestStatus.PENDING);
        examRequestRepository.save(examRequest);
    }
}

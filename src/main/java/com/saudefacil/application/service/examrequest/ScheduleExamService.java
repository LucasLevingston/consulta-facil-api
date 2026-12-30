package com.saudefacil.application.service.examrequest;

import com.saudefacil.api.dto.examscheduling.ExamSchedulingResponseDTO;
import com.saudefacil.api.dto.examscheduling.ScheduleExamDTO;
import com.saudefacil.application.port.in.examrequest.ScheduleExamUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ExamLab;
import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.entity.ExamScheduling;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.enums.ExamSchedulingStatus;
import com.saudefacil.domain.port.out.examlab.ExamLabRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamSchedulingRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ScheduleExamService implements ScheduleExamUseCase {

    private final ExamRequestRepositoryPort examRequestRepository;
    private final ExamLabRepositoryPort examLabRepository;
    private final ExamSchedulingRepositoryPort examSchedulingRepository;
    private final ExamSlotValidator slotValidator;

    @Transactional
    @Override
    public ExamSchedulingResponseDTO execute(String patientUserId, ScheduleExamDTO dto) {
        // Locked before the status check: a duplicate submit waits here and then sees SCHEDULED.
        ExamRequest examRequest = examRequestRepository.findByIdForUpdate(dto.getExamRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("ExamRequest", dto.getExamRequestId()));

        if (!examRequest.getPatient().getUser().getId().equals(patientUserId)) {
            throw new BadRequestException("Exam request does not belong to the authenticated patient");
        }

        if (examRequest.getStatus() == ExamRequestStatus.SCHEDULED) {
            throw new BadRequestException("Exam is already scheduled");
        }
        if (examRequest.getStatus() != ExamRequestStatus.PENDING) {
            throw new BadRequestException("Only pending exam requests can be scheduled");
        }

        ExamLab examLab = examLabRepository.findByIdForUpdate(dto.getExamLabId())
                .orElseThrow(() -> new ResourceNotFoundException("ExamLab", dto.getExamLabId()));

        slotValidator.validate(dto.getExamLabId(), dto.getScheduledDate(), dto.getScheduledTime());

        boolean slotTaken = examSchedulingRepository
                .findByExamLabIdAndScheduledDate(dto.getExamLabId(), dto.getScheduledDate())
                .stream()
                .anyMatch(s -> s.getStatus() == ExamSchedulingStatus.SCHEDULED
                        && s.getScheduledTime().equals(dto.getScheduledTime()));

        if (slotTaken) {
            throw new BadRequestException("The selected time slot is no longer available");
        }

        // ExamRequest has a one-to-one scheduling: rebooking a cancelled exam reuses its row.
        ExamScheduling scheduling = examSchedulingRepository.findByExamRequestId(examRequest.getId())
                .stream()
                .findFirst()
                .orElseGet(() -> ExamScheduling.builder().examRequest(examRequest).build());
        scheduling.setExamLab(examLab);
        scheduling.setScheduledDate(dto.getScheduledDate());
        scheduling.setScheduledTime(dto.getScheduledTime());
        scheduling.setNotes(dto.getNotes());
        scheduling.setStatus(ExamSchedulingStatus.SCHEDULED);
        scheduling = examSchedulingRepository.save(scheduling);

        examRequest.setStatus(ExamRequestStatus.SCHEDULED);
        examRequestRepository.save(examRequest);

        return toDTO(scheduling);
    }

    static ExamSchedulingResponseDTO toDTO(ExamScheduling s) {
        return ExamSchedulingResponseDTO.builder()
                .id(s.getId())
                .examRequestId(s.getExamRequest().getId())
                .examName(s.getExamRequest().getExamName() != null ? s.getExamRequest().getExamName().name() : null)
                .examLabId(s.getExamLab().getId())
                .examLabName(s.getExamLab().getName())
                .examLabAddress(s.getExamLab().getAddress())
                .examLabCity(s.getExamLab().getCity())
                .examLabPhone(s.getExamLab().getPhone())
                .scheduledDate(s.getScheduledDate())
                .scheduledTime(s.getScheduledTime())
                .status(s.getStatus())
                .notes(s.getNotes())
                .createdAt(s.getCreatedAt())
                .build();
    }
}

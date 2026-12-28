package com.saudefacil.application.service.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import com.saudefacil.api.dto.exam.ReviewExamRequestDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.application.port.in.examrequest.ReviewExamUseCase;
import com.saudefacil.domain.port.out.StoragePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewExamService implements ReviewExamUseCase {

    private final ExamRequestRepositoryPort examRequestRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final StoragePort storagePort;

    @Transactional
    public ExamRequestResponseDTO execute(String examId, String professionalUserId, ReviewExamRequestDTO dto) {
        ExamRequest examRequest = examRequestRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamRequest", examId));

        var professional = professionalProfileRepository.findByUserId(professionalUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional profile not found for user: " + professionalUserId));

        if (!examRequest.getProfessional().getId().equals(professional.getId())) {
            throw new BadRequestException("You can only review exam requests assigned to you");
        }

        if (examRequest.getStatus() != ExamRequestStatus.UPLOADED) {
            throw new BadRequestException("Only uploaded exam requests can be reviewed. Current status: " + examRequest.getStatus());
        }

        examRequest.setProfessionalNotes(dto.getProfessionalNotes());
        examRequest.setStatus(ExamRequestStatus.REVIEWED);

        ExamRequest saved = examRequestRepository.save(examRequest);
        return toResponseDTO(saved);
    }

    private ExamRequestResponseDTO toResponseDTO(ExamRequest e) {
        return ExamRequestResponseDTO.builder()
                .id(e.getId())
                .appointmentId(e.getAppointment().getId())
                .professionalId(e.getProfessional().getId())
                .professionalName(e.getProfessional().getUser().getName())
                .patientId(e.getPatient().getId())
                .patientName(e.getPatient().getUser().getName())
                .examName(e.getExamName())
                .instructions(e.getInstructions())
                .status(e.getStatus())
                .fileUrl(storagePort.resolveUrl(e.getFileUrl()))
                .fileName(e.getFileName())
                .professionalNotes(e.getProfessionalNotes())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}

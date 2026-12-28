package com.saudefacil.application.service.examrequest;

import com.saudefacil.core.security.FileContentValidator;
import com.saudefacil.domain.enums.UploadFileType;
import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.exception.ServiceUnavailableException;
import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.application.port.in.examrequest.UploadExamUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UploadExamService implements UploadExamUseCase {

    private final ExamRequestRepositoryPort examRequestRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final StoragePort storagePort;
    private final FileContentValidator fileValidator;

    @Transactional
    public ExamRequestResponseDTO execute(String examId, String patientUserId, MultipartFile file) {
        ExamRequest examRequest = examRequestRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamRequest", examId));

        var patient = patientProfileRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for user: " + patientUserId));

        if (!examRequest.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("You can only upload files for your own exam requests");
        }

        if (examRequest.getStatus() == ExamRequestStatus.REVIEWED) {
            throw new BadRequestException("Cannot upload file for an already reviewed exam request");
        }

        String fileUrl;
        try {
            byte[] content = file.getBytes();
            UploadFileType type = fileValidator.requireClinicalFile(content);
            fileUrl = storagePort.upload(content, type.storageName(), type.contentType(), "exams");
        } catch (java.io.IOException e) {
            throw new RuntimeException("Failed to upload exam file", e);
        }

        if (fileUrl.isBlank()) {
            throw new ServiceUnavailableException("Envio de exame indisponível: armazenamento não configurado");
        }

        examRequest.setFileUrl(fileUrl);
        examRequest.setFileName(file.getOriginalFilename());
        examRequest.setStatus(ExamRequestStatus.UPLOADED);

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

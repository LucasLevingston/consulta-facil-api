package com.saudefacil.application.service.examrequest;

import com.saudefacil.api.dto.exam.ExamRequestResponseDTO;
import com.saudefacil.application.port.in.examrequest.GetMyExamsUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.entity.ExamScheduling;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ExamRequestStatus;
import com.saudefacil.domain.enums.ExamSchedulingStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import com.saudefacil.domain.port.out.StoragePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GetMyExamsService implements GetMyExamsUseCase {

    private final ExamRequestRepositoryPort examRequestRepository;
    private final UserRepositoryPort userRepository;
    private final StoragePort storagePort;

    @Transactional(readOnly = true)
    @Override
    public List<ExamRequestResponseDTO> execute(String userId, ExamRequestStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        List<ExamRequest> exams = fetchExams(user, status);

        return exams.stream().map(this::toDTO).toList();
    }

    private List<ExamRequest> fetchExams(User user, ExamRequestStatus status) {
        if (user.getRole() == UserRole.PATIENT) {
            return status != null
                    ? examRequestRepository.findByPatientUserIdAndStatus(user.getId(), status)
                    : examRequestRepository.findByPatientUserId(user.getId());
        }
        return status != null
                ? examRequestRepository.findByProfessionalUserIdAndStatus(user.getId(), status)
                : examRequestRepository.findByProfessionalUserId(user.getId());
    }

    private ExamRequestResponseDTO toDTO(ExamRequest e) {
        ExamRequestResponseDTO.ExamRequestResponseDTOBuilder builder = ExamRequestResponseDTO.builder()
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
                .updatedAt(e.getUpdatedAt());

        ExamScheduling scheduling = e.getScheduling();
        // A cancelled booking stays on the row (the request goes back to PENDING): do not expose its lab/time.
        if (scheduling != null && scheduling.getStatus() != ExamSchedulingStatus.CANCELLED) {
            builder.schedulingId(scheduling.getId())
                    .scheduledAt(LocalDateTime.of(scheduling.getScheduledDate(), scheduling.getScheduledTime()))
                    .labName(scheduling.getExamLab().getName())
                    .labAddress(scheduling.getExamLab().getAddress())
                    .labPhone(scheduling.getExamLab().getPhone());
        }

        return builder.build();
    }
}

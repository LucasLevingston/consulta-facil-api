package com.consultafacil.application.service.examrequest;

import com.consultafacil.api.dto.exam.ExamRequestResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import com.consultafacil.application.port.in.examrequest.GetExamsByAppointmentUseCase;
import com.consultafacil.domain.port.out.StoragePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetExamsByAppointmentService implements GetExamsByAppointmentUseCase {

    private final ExamRequestRepositoryPort examRequestRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final UserRepositoryPort userRepository;
    private final OwnershipValidator ownershipValidator;
    private final StoragePort storagePort;

    @Override
    @Transactional(readOnly = true)
    public List<ExamRequestResponseDTO> execute(String appointmentId, String authenticatedUserId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        if (!isAdmin(authenticatedUserId)) {
            ownershipValidator.verifyAppointmentAccess(appointment, authenticatedUserId);
        }
        return examRequestRepository.findByAppointmentId(appointmentId).stream()
                .map(e -> ExamRequestResponseDTO.builder()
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
                        .build())
                .toList();
    }

    private boolean isAdmin(String userId) {
        return userRepository.findById(userId)
                .map(u -> u.getRole() == UserRole.ADMIN)
                .orElse(false);
    }
}

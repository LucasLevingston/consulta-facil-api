package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.ClinicalNoteResponseDTO;
import com.saudefacil.application.port.in.appointment.GetClinicalNoteUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ClinicalNote;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GetClinicalNoteService implements GetClinicalNoteUseCase {

    private final ClinicalNoteRepositoryPort clinicalNoteRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final OwnershipValidator ownershipValidator;

    @Override
    @Transactional(readOnly = true)
    public Optional<ClinicalNoteResponseDTO> execute(String appointmentId, String authenticatedUserId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        ownershipValidator.verifyAppointmentAccess(appointment, authenticatedUserId);
        return clinicalNoteRepository.findByAppointmentId(appointmentId)
                .map(GetClinicalNoteService::toResponseDTO);
    }

    static ClinicalNoteResponseDTO toResponseDTO(ClinicalNote p) {
        return ClinicalNoteResponseDTO.builder()
                .id(p.getId())
                .appointmentId(p.getAppointment().getId())
                .clinicalNotes(p.getClinicalNotes())
                .diagnosis(p.getDiagnosis())
                .diagnosisCid(p.getDiagnosisCid())
                .prescription(p.getPrescription())
                .examRequests(p.getExamRequests())
                .treatmentPlan(p.getTreatmentPlan())
                .followUpInstructions(p.getFollowUpInstructions())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}

package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.appointment.MedicalHistoryResponseDTO;
import com.saudefacil.application.port.in.patient.GetMedicalHistoryUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalHistoryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GetMedicalHistoryService implements GetMedicalHistoryUseCase {

    private final MedicalHistoryRepositoryPort medicalHistoryRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final OwnershipValidator ownershipValidator;
    private final MedicalHistoryMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<MedicalHistoryResponseDTO> execute(String appointmentId, String authenticatedUserId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        ownershipValidator.verifyAppointmentAccess(appointment, authenticatedUserId);
        return medicalHistoryRepository.findByAppointmentId(appointmentId)
                .map(mapper::toResponseDTO);
    }
}

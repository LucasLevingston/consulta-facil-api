package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.appointment.MedicalHistoryResponseDTO;
import com.saudefacil.api.dto.appointment.SaveMedicalHistoryDTO;
import com.saudefacil.application.port.in.patient.SaveMedicalHistoryUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.MedicalHistory;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalHistoryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SaveMedicalHistoryService implements SaveMedicalHistoryUseCase {

    private final MedicalHistoryRepositoryPort medicalHistoryRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final OwnershipValidator ownershipValidator;
    private final MedicalHistoryMapper mapper;

    @Override
    @Transactional
    public MedicalHistoryResponseDTO execute(String appointmentId, String userId, SaveMedicalHistoryDTO dto) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        ownershipValidator.verifyAppointmentAccess(appointment, userId);

        MedicalHistory medicalHistory = medicalHistoryRepository.findByAppointmentId(appointmentId)
                .orElse(MedicalHistory.builder().appointment(appointment).build());

        medicalHistory.setChiefComplaint(dto.getChiefComplaint());
        medicalHistory.setCurrentMedications(dto.getCurrentMedications());
        medicalHistory.setAllergies(dto.getAllergies());
        medicalHistory.setMedicalHistory(dto.getMedicalHistory());
        medicalHistory.setFamilyHistory(dto.getFamilyHistory());
        medicalHistory.setObservations(dto.getObservations());

        return mapper.toResponseDTO(medicalHistoryRepository.save(medicalHistory));
    }
}

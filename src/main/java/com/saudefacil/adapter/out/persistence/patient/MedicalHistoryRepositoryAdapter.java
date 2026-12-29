package com.saudefacil.adapter.out.persistence.patient;

import com.saudefacil.domain.entity.MedicalHistory;
import com.saudefacil.domain.port.out.patient.MedicalHistoryRepositoryPort;
import com.saudefacil.domain.repository.patient.MedicalHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MedicalHistoryRepositoryAdapter implements MedicalHistoryRepositoryPort {

    private final MedicalHistoryRepository medicalHistoryRepository;

    @Override
    public MedicalHistory save(MedicalHistory history) {
        return medicalHistoryRepository.save(history);
    }

    @Override
    public Optional<MedicalHistory> findByAppointmentId(String appointmentId) {
        return medicalHistoryRepository.findByAppointmentId(appointmentId);
    }
}

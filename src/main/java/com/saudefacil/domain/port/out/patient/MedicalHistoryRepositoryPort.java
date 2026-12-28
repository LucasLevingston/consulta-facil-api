package com.saudefacil.domain.port.out.patient;

import com.saudefacil.domain.entity.MedicalHistory;

import java.util.Optional;

public interface MedicalHistoryRepositoryPort {

    MedicalHistory save(MedicalHistory history);

    Optional<MedicalHistory> findByAppointmentId(String appointmentId);
}

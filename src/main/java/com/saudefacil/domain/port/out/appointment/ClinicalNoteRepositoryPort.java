package com.saudefacil.domain.port.out.appointment;

import com.saudefacil.domain.entity.ClinicalNote;

import java.util.Optional;

public interface ClinicalNoteRepositoryPort {

    ClinicalNote save(ClinicalNote note);

    Optional<ClinicalNote> findByAppointmentId(String appointmentId);
}

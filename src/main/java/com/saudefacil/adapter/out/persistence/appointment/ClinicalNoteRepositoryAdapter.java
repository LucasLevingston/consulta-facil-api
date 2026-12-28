package com.saudefacil.adapter.out.persistence.appointment;

import com.saudefacil.domain.entity.ClinicalNote;
import com.saudefacil.domain.port.out.appointment.ClinicalNoteRepositoryPort;
import com.saudefacil.domain.repository.appointment.ClinicalNoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClinicalNoteRepositoryAdapter implements ClinicalNoteRepositoryPort {

    private final ClinicalNoteRepository clinicalNoteRepository;

    @Override
    public ClinicalNote save(ClinicalNote note) {
        return clinicalNoteRepository.save(note);
    }

    @Override
    public Optional<ClinicalNote> findByAppointmentId(String appointmentId) {
        return clinicalNoteRepository.findByAppointmentId(appointmentId);
    }
}

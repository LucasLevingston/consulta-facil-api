package com.saudefacil.api.controller;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.repository.appointment.AppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Creates the care relationship (a prior non-walk-in appointment) that procedure requests require. */
@Component
class ProcedureCareLinkFixture {

    @Autowired private AppointmentRepository appointmentRepository;

    void link(PatientProfile patient, ProfessionalProfile professional) {
        appointmentRepository.saveAndFlush(Appointment.builder()
                .patient(patient)
                .professional(professional)
                .scheduledAt(LocalDateTime.now().minusDays(7))
                .reason("Consulta prévia")
                .modality(AppointmentModality.IN_PERSON)
                .status(AppointmentStatus.CONFIRMED)
                .build());
    }
}

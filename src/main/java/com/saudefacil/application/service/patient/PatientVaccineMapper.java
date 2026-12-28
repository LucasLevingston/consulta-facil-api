package com.saudefacil.application.service.patient;

import com.saudefacil.api.dto.patient.PatientVaccineDTO;
import com.saudefacil.domain.entity.PatientVaccine;
import org.springframework.stereotype.Component;

@Component
public class PatientVaccineMapper {

    public PatientVaccineDTO toDTO(PatientVaccine v) {
        return new PatientVaccineDTO(v.getId(), v.getVaccineName(), v.getDoseNumber(), v.getAdministeredAt(), v.getNotes());
    }
}

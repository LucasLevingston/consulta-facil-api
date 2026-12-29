package com.saudefacil.domain.port.out.patient;

import com.saudefacil.domain.entity.PatientVaccine;

import java.util.List;
import java.util.Optional;

public interface PatientVaccineRepositoryPort {

    PatientVaccine save(PatientVaccine vaccine);

    /** Every record, archived ones included: for the holder's data export and record checks. */
    List<PatientVaccine> findByPatientProfileId(String patientProfileId);

    /** Only what is still shown on screen. */
    List<PatientVaccine> findActiveByPatientProfileId(String patientProfileId);

    /** Empty when archived. */
    Optional<PatientVaccine> findById(String id);
}

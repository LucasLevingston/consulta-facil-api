package com.saudefacil.domain.port.out.patient;

import com.saudefacil.domain.entity.PatientDocument;

import java.util.List;
import java.util.Optional;

public interface PatientDocumentRepositoryPort {

    PatientDocument save(PatientDocument document);

    /** Every record, archived ones included: for the holder's data export and record checks. */
    List<PatientDocument> findByPatientProfileId(String patientProfileId);

    /** Only what is still shown on screen. */
    List<PatientDocument> findActiveByPatientProfileId(String patientProfileId);

    /** Empty when archived. */
    Optional<PatientDocument> findById(String id);
}

package com.saudefacil.domain.repository.patient;

import com.saudefacil.domain.entity.PatientDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientDocumentRepository extends JpaRepository<PatientDocument, String> {
    List<PatientDocument> findByPatientProfileId(String patientProfileId);

    List<PatientDocument> findByPatientProfileIdAndArchivedAtIsNull(String patientProfileId);
}

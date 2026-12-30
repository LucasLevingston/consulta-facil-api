package com.saudefacil.domain.port.out.patient;

import com.saudefacil.domain.entity.PatientProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PatientProfileRepositoryPort {

    PatientProfile save(PatientProfile profile);

    Optional<PatientProfile> findById(String id);

    Optional<PatientProfile> findByUserId(String userId);

    /** Same as {@link #findByUserId} but locks the row until the surrounding transaction commits. */
    Optional<PatientProfile> findByUserIdForUpdate(String userId);

    Page<PatientProfile> findAll(Pageable pageable);

    Page<PatientProfile> search(String term, Pageable pageable);
}

package com.saudefacil.domain.port.out.dependent;

import com.saudefacil.domain.entity.Dependent;

import java.util.List;
import java.util.Optional;

public interface DependentRepositoryPort {
    Dependent save(Dependent dependent);
    /** Archived dependents are left out. */
    List<Dependent> findByGuardianId(String guardianUserId);
    /** Empty when archived. */
    Optional<Dependent> findById(String id);
}

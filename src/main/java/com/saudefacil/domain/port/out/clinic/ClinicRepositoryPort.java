package com.saudefacil.domain.port.out.clinic;

import com.saudefacil.domain.entity.Clinic;

import java.util.List;
import java.util.Optional;

public interface ClinicRepositoryPort {

    Clinic save(Clinic clinic);

    Clinic saveAndFlush(Clinic clinic);

    Optional<Clinic> findById(String id);

    /** Loads the clinic with a row lock held until the transaction ends. */
    Optional<Clinic> findByIdForUpdate(String id);

    List<Clinic> findByOwnerId(String ownerId);

    List<Clinic> findByStatus(String status);

    Optional<Clinic> findByIdWithMembers(String id);

    List<Clinic> findNearby(double lat, double lng, double radiusKm);
}

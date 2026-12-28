package com.consultafacil.domain.port.out.examlab;

import com.consultafacil.domain.entity.ExamLab;

import java.util.List;
import java.util.Optional;

public interface ExamLabRepositoryPort {

    ExamLab save(ExamLab examLab);

    Optional<ExamLab> findById(String id);

    /** Row lock held until commit, so two bookings of one lab cannot both see a slot as free. */
    Optional<ExamLab> findByIdForUpdate(String id);

    List<ExamLab> findByStatus(String status);

    List<ExamLab> findNearby(double lat, double lng, double radiusKm);

    void deleteById(String id);
}

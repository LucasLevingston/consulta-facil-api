package com.saudefacil.domain.repository.dependent;

import com.saudefacil.domain.entity.Dependent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DependentRepository extends JpaRepository<Dependent, String> {
    List<Dependent> findByGuardianIdAndArchivedAtIsNull(String guardianUserId);
}

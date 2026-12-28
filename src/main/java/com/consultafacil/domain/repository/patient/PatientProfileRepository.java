package com.consultafacil.domain.repository.patient;

import com.consultafacil.domain.entity.PatientProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, String> {

    @EntityGraph(attributePaths = {"user"})
    @Override
    Page<PatientProfile> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    @Query("""
            SELECT p FROM PatientProfile p JOIN p.user u
            WHERE LOWER(u.name) LIKE LOWER(CONCAT('%', :term, '%'))
               OR LOWER(u.email) LIKE LOWER(CONCAT('%', :term, '%'))
               OR u.cpf LIKE CONCAT('%', :term, '%')
               OR u.phone LIKE CONCAT('%', :term, '%')
            """)
    Page<PatientProfile> search(@Param("term") String term, Pageable pageable);

    Optional<PatientProfile> findByUserId(String userId);
}

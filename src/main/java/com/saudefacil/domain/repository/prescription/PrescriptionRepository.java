package com.saudefacil.domain.repository.prescription;

import com.saudefacil.domain.entity.Prescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, String> {

    List<Prescription> findByAppointmentIdOrderByCreatedAtDesc(String appointmentId);

    Page<Prescription> findByPatientIdOrderByCreatedAtDesc(String patientId, Pageable pageable);

    @Query("SELECT p FROM Prescription p WHERE p.patient.id = :patientId "
            + "AND p.appointment.archivedAt IS NULL ORDER BY p.createdAt DESC")
    Page<Prescription> findVisibleByPatientId(@Param("patientId") String patientId, Pageable pageable);

    List<Prescription> findByProfessionalIdAndAppointmentId(String professionalId, String appointmentId);
}

package com.consultafacil.domain.repository.procedurerequest;

import java.util.Optional;
import com.consultafacil.domain.entity.ProcedureRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProcedureRequestRepository extends JpaRepository<ProcedureRequest, String> {
    Optional<ProcedureRequest> findByAppointmentId(String appointmentId);
    List<ProcedureRequest> findByPatientId(String patientId);
    List<ProcedureRequest> findByProfessionalId(String professionalId);
}

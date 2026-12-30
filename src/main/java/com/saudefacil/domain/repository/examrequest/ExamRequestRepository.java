package com.saudefacil.domain.repository.examrequest;

import com.saudefacil.domain.entity.ExamRequest;
import com.saudefacil.domain.enums.ExamRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRequestRepository extends JpaRepository<ExamRequest, String> {

    List<ExamRequest> findByAppointmentId(String appointmentId);

    List<ExamRequest> findByPatientId(String patientId);

    List<ExamRequest> findByPatient_User_Id(String userId);

    List<ExamRequest> findByPatient_User_IdAndStatus(String userId, ExamRequestStatus status);

    List<ExamRequest> findByProfessional_User_Id(String userId);

    List<ExamRequest> findByProfessional_User_IdAndStatus(String userId, ExamRequestStatus status);

    /** Row lock (SELECT ... FOR UPDATE) so two bookings of the same exam request run one after another. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ExamRequest e WHERE e.id = :id")
    Optional<ExamRequest> findByIdForUpdate(@Param("id") String id);
}

package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

/**
 * Tells whether an account has clinical records, which are kept identified for at least 20 years after the
 * last one, for every profession. Nothing here or in the account closing ever purges them. Anamneses and
 * clinical notes cannot exist without an appointment (database constraint), so appointments cover them.
 */
@Component
@RequiredArgsConstructor
public class ClinicalRecordsChecker {

    private final ExamRequestRepositoryPort examRequests;
    private final PrescriptionRepositoryPort prescriptions;
    private final ProcedureRequestRepositoryPort procedureRequests;

    public boolean hasRecords(User user) {
        return hasPatientRecords(user.getPatientProfile()) || hasProfessionalRecords(user.getProfessionalProfile());
    }

    private boolean hasPatientRecords(PatientProfile patient) {
        return patient != null && (!patient.getAppointments().isEmpty()
                || patient.getMedicalRecord() != null
                || !patient.getVaccines().isEmpty()
                || !patient.getDocuments().isEmpty()
                || !examRequests.findByPatientId(patient.getId()).isEmpty()
                || prescriptions.findByPatientIdOrderByCreatedAtDesc(patient.getId(), Pageable.ofSize(1)).hasContent()
                || !procedureRequests.findByPatientId(patient.getId()).isEmpty());
    }

    private boolean hasProfessionalRecords(ProfessionalProfile professional) {
        return professional != null && (!professional.getAppointments().isEmpty()
                || !examRequests.findByProfessionalUserId(professional.getUser().getId()).isEmpty()
                || !procedureRequests.findByProfessionalId(professional.getId()).isEmpty());
    }
}

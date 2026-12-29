package com.saudefacil.application.service.user;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.examrequest.ExamRequestRepositoryPort;
import com.saudefacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import com.saudefacil.domain.port.out.patient.EmergencyContactRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalHistoryRepositoryPort;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientVaccineRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import static com.saudefacil.application.service.user.ExportRowUtils.row;

/** Health data the holder is the patient of. */
@Component
@RequiredArgsConstructor
public class HealthDataExporter {

    private final MedicalRecordRepositoryPort medicalRecords;
    private final MedicalHistoryRepositoryPort medicalHistories;
    private final PatientVaccineRepositoryPort vaccines;
    private final EmergencyContactRepositoryPort emergencyContacts;
    private final PatientDocumentRepositoryPort documents;
    private final PatientInsuranceRepositoryPort insurances;
    private final PrescriptionRepositoryPort prescriptions;
    private final ExamRequestRepositoryPort examRequests;
    private final AppointmentRepositoryPort appointments;

    public Map<String, Object> export(String userId, PatientProfile profile) {
        String profileId = profile.getId();
        return row(
                "medicalRecord", medicalRecords.findByPatientProfileId(profileId).map(r -> row(
                        "bloodType", r.getBloodType(), "height", r.getHeight(), "weight", r.getWeight(),
                        "allergies", r.getAllergies(), "currentMedication", r.getCurrentMedication(),
                        "familyMedicalHistory", r.getFamilyMedicalHistory(),
                        "pastMedicalHistory", r.getPastMedicalHistory())).orElse(null),
                "anamneses", anamneses(profileId),
                "vaccines", vaccines.findByPatientProfileId(profileId).stream().map(v -> row(
                        "name", v.getVaccineName(), "dose", v.getDoseNumber(),
                        "administeredAt", v.getAdministeredAt(), "notes", v.getNotes())).toList(),
                "emergencyContacts", emergencyContacts.findByPatientProfileId(profileId).stream().map(c -> row(
                        "name", c.getName(), "phone", c.getPhone(), "email", c.getEmail(),
                        "relationship", c.getRelationship())).toList(),
                "documents", documents.findByPatientProfileId(profileId).stream().map(d -> row(
                        "type", d.getDocumentType(), "label", d.getDocumentLabel(),
                        "fileName", d.getFileName(), "uploadedAt", d.getUploadedAt())).toList(),
                "insurances", insurances(userId, profileId),
                "prescriptions", prescriptions
                        .findByPatientIdOrderByCreatedAtDesc(profileId, Pageable.unpaged()).stream().map(p -> row(
                                "medications", p.getMedications(), "instructions", p.getInstructions(),
                                "validUntil", p.getValidUntil(), "createdAt", p.getCreatedAt())).toList(),
                "exams", examRequests.findByPatientUserId(userId).stream().map(e -> row(
                        "exam", e.getExamName(), "status", e.getStatus(), "instructions", e.getInstructions(),
                        "fileName", e.getFileName(), "createdAt", e.getCreatedAt())).toList());
    }

    private List<Map<String, Object>> anamneses(String profileId) {
        return appointments.findByPatientId(profileId, Pageable.unpaged()).getContent().stream()
                .map(Appointment::getId)
                .map(id -> medicalHistories.findByAppointmentId(id).orElse(null))
                .filter(Objects::nonNull)
                .map(h -> row(
                        "chiefComplaint", h.getChiefComplaint(), "currentMedications", h.getCurrentMedications(),
                        "allergies", h.getAllergies(), "medicalHistory", h.getMedicalHistory(),
                        "familyHistory", h.getFamilyHistory(), "observations", h.getObservations(),
                        "createdAt", h.getCreatedAt()))
                .toList();
    }

    // Insurance rows may be keyed by the account or by the patient profile.
    private List<Map<String, Object>> insurances(String userId, String profileId) {
        return Stream.of(userId, profileId)
                .flatMap(id -> insurances.findByPatientId(id).stream())
                .map(i -> row(
                        "plan", i.getPlan() != null ? i.getPlan().getName() : null,
                        "memberNumber", i.getMemberNumber(), "holderName", i.getHolderName(),
                        "validUntil", i.getValidUntil()))
                .toList();
    }
}

package com.saudefacil.application.service.prescription;

import java.time.Clock;
import com.saudefacil.api.dto.prescription.IssuePrescriptionRequest;
import com.saudefacil.api.dto.prescription.PrescriptionDTO;
import com.saudefacil.application.port.in.prescription.IssuePrescriptionUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.exception.ServiceUnavailableException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.Prescription;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.exception.InvalidStateException;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class IssuePrescriptionService implements IssuePrescriptionUseCase {

    private static final Duration EMAIL_LINK_TTL = Duration.ofDays(7);

    private final ProfessionalProfileRepositoryPort professionalRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final PrescriptionRepositoryPort prescriptionRepository;
    private final PrescriptionPdfGenerator pdfGenerator;
    private final StoragePort storagePort;
    private final EmailPort emailPort;
    private final Clock clock;

    @Override
    @Transactional
    public PrescriptionDTO execute(String professionalUserId, IssuePrescriptionRequest request) {
        ProfessionalProfile professional = professionalRepository.findByUserId(professionalUserId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", professionalUserId));

        Appointment appointment = appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", request.appointmentId()));

        if (!appointment.getProfessional().getId().equals(professional.getId())) {
            throw new InvalidStateException("PRESCRIPTION_FORBIDDEN: Profissional não é responsável por esta consulta");
        }

        if (appointment.getScheduledAt().isBefore(LocalDateTime.now(clock).minusHours(48))) {
            throw new InvalidStateException("PRESCRIPTION_WINDOW_EXPIRED: Prescrições só podem ser emitidas dentro de 48h da consulta");
        }

        LocalDate issuedAt = LocalDate.now(clock);
        if (request.validUntil() != null && request.validUntil().isBefore(issuedAt)) {
            throw new BadRequestException("PRESCRIPTION_VALIDITY_BEFORE_ISSUE: A validade não pode ser anterior à data de emissão");
        }

        PatientProfile patient = appointment.getPatient();
        String patientName = patient.getUser() != null ? patient.getUser().getName() : "Paciente";
        String professionalName = professional.getUser() != null ? professional.getUser().getName() : "Profissional";
        String licenseNumber = professional.getLicenseNumber();
        String specialty = professional.getSpecialty() != null ? professional.getSpecialty().name() : "";

        byte[] pdfBytes = pdfGenerator.generate(
                professionalName, licenseNumber, specialty,
                patientName, request.medications(), request.instructions(),
                request.validUntil(), issuedAt);

        String pdfUrl = storagePort.upload(pdfBytes, request.appointmentId() + ".pdf",
                "application/pdf", "prescriptions/" + request.appointmentId());

        if (pdfUrl == null || pdfUrl.isBlank()) {
            throw new ServiceUnavailableException("Emissão de receita indisponível: armazenamento não configurado");
        }

        Prescription prescription = Prescription.builder()
                .appointment(appointment)
                .professional(professional)
                .patient(patient)
                .medications(request.medications())
                .instructions(request.instructions())
                .validUntil(request.validUntil())
                .pdfUrl(pdfUrl)
                .build();

        prescription = prescriptionRepository.save(prescription);

        if (patient.getUser() != null && patient.getUser().getEmail() != null) {
            try {
                // The email link is the only copy the patient gets, so it lives for the longest
                // lifetime SigV4 allows (7 days). See the report for the trade-off.
                String emailLink = storagePort.resolveUrl(pdfUrl, EMAIL_LINK_TTL);
                emailPort.sendPrescriptionAvailable(patient.getUser().getEmail(), patientName, emailLink);
            } catch (Exception e) {
                // email failure must not roll back the prescription
            }
        }

        return toDTO(prescription, professionalName, patientName, storagePort.resolveUrl(pdfUrl));
    }

    static PrescriptionDTO toDTO(Prescription p, String professionalName, String patientName, String pdfUrl) {
        return new PrescriptionDTO(
                p.getId(),
                p.getAppointment() != null ? p.getAppointment().getId() : null,
                professionalName,
                patientName,
                p.getMedications(),
                p.getInstructions(),
                p.getValidUntil(),
                pdfUrl,
                p.getCreatedAt());
    }
}

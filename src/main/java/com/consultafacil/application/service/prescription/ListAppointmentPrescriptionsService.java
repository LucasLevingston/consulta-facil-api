package com.consultafacil.application.service.prescription;

import com.consultafacil.api.dto.prescription.PrescriptionDTO;
import com.consultafacil.application.port.in.prescription.ListAppointmentPrescriptionsUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.StoragePort;
import com.consultafacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListAppointmentPrescriptionsService implements ListAppointmentPrescriptionsUseCase {

    private final PrescriptionRepositoryPort prescriptionRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final UserRepositoryPort userRepository;
    private final OwnershipValidator ownershipValidator;
    private final StoragePort storagePort;

    @Override
    @Transactional(readOnly = true)
    public List<PrescriptionDTO> execute(String userId, String appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        if (!isAdmin(userId)) {
            ownershipValidator.verifyAppointmentAccess(appointment, userId);
        }
        return prescriptionRepository.findByAppointmentIdOrderByCreatedAtDesc(appointmentId)
                .stream()
                .map(p -> {
                    String professionalName = p.getProfessional() != null && p.getProfessional().getUser() != null
                            ? p.getProfessional().getUser().getName() : null;
                    String patientName = p.getPatient() != null && p.getPatient().getUser() != null
                            ? p.getPatient().getUser().getName() : null;
                    return IssuePrescriptionService.toDTO(p, professionalName, patientName,
                            storagePort.resolveUrl(p.getPdfUrl()));
                })
                .toList();
    }

    private boolean isAdmin(String userId) {
        return userRepository.findById(userId)
                .map(u -> u.getRole() == UserRole.ADMIN)
                .orElse(false);
    }
}

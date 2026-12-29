package com.saudefacil.application.service.prescription;

import com.saudefacil.application.port.in.prescription.DownloadPrescriptionUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Prescription;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.StoragePort;
import com.saudefacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DownloadPrescriptionService implements DownloadPrescriptionUseCase {

    private final PrescriptionRepositoryPort prescriptionRepository;
    private final UserRepositoryPort userRepository;
    private final OwnershipValidator ownershipValidator;
    private final StoragePort storagePort;

    @Override
    @Transactional(readOnly = true)
    public String execute(String userId, String prescriptionId) {
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .filter(found -> !found.getAppointment().isArchived())
                .orElseThrow(() -> new ResourceNotFoundException("Prescription", prescriptionId));
        if (!isAdmin(userId)) {
            ownershipValidator.verifyAppointmentAccess(prescription.getAppointment(), userId);
        }
        return storagePort.resolveUrl(prescription.getPdfUrl());
    }

    private boolean isAdmin(String userId) {
        return userRepository.findById(userId)
                .map(u -> u.getRole() == UserRole.ADMIN)
                .orElse(false);
    }
}

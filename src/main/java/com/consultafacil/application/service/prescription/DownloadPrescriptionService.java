package com.consultafacil.application.service.prescription;

import com.consultafacil.application.port.in.prescription.DownloadPrescriptionUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.Prescription;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.StoragePort;
import com.consultafacil.domain.port.out.prescription.PrescriptionRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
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

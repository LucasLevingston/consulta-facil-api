package com.saudefacil.application.port.in.prescription;

import com.saudefacil.api.dto.prescription.IssuePrescriptionRequest;
import com.saudefacil.api.dto.prescription.PrescriptionDTO;

public interface IssuePrescriptionUseCase {
    PrescriptionDTO execute(String professionalUserId, IssuePrescriptionRequest request);
}

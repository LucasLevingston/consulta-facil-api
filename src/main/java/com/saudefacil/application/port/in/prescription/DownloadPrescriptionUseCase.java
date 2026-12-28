package com.saudefacil.application.port.in.prescription;

public interface DownloadPrescriptionUseCase {
    String execute(String userId, String prescriptionId);
}

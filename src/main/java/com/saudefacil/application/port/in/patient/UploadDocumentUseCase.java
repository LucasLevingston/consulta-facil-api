package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.PatientDocumentResponseDTO;
import com.saudefacil.domain.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;

public interface UploadDocumentUseCase {

    PatientDocumentResponseDTO execute(String userId, MultipartFile file, DocumentType documentType, String documentLabel);
}

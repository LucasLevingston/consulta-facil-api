package com.consultafacil.application.service.patient;

import com.consultafacil.api.dto.patient.PatientDocumentResponseDTO;
import com.consultafacil.domain.entity.PatientDocument;
import org.springframework.stereotype.Component;

@Component
public class PatientDocumentMapper {

    /** @param fileUrl already resolved for the caller (short-lived read URL) */
    public PatientDocumentResponseDTO toDTO(PatientDocument d, String fileUrl) {
        return new PatientDocumentResponseDTO(
                d.getId(),
                d.getDocumentType() != null ? d.getDocumentType().name() : null,
                d.getDocumentLabel(),
                fileUrl,
                d.getFileName(),
                d.getUploadedAt() != null ? d.getUploadedAt().toString() : null
        );
    }
}

package com.saudefacil.application.service.patient;

import com.saudefacil.core.security.FileContentValidator;
import com.saudefacil.domain.enums.UploadFileType;
import com.saudefacil.api.dto.patient.PatientDocumentResponseDTO;
import com.saudefacil.application.port.in.patient.UploadDocumentUseCase;
import com.saudefacil.core.exception.ServiceUnavailableException;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.enums.DocumentType;
import com.saudefacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import com.saudefacil.domain.port.out.StoragePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class UploadDocumentService implements UploadDocumentUseCase {

    private final PatientProfileFinder profileFinder;
    private final PatientDocumentRepositoryPort documentRepository;
    private final StoragePort storagePort;
    private final PatientDocumentMapper mapper;
    private final FileContentValidator fileValidator;

    @Override
    @Transactional
    public PatientDocumentResponseDTO execute(String userId, MultipartFile file,
                                               DocumentType documentType, String documentLabel) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        String fileUrl;
        try {
            byte[] content = file.getBytes();
            UploadFileType type = fileValidator.requireClinicalFile(content);
            fileUrl = storagePort.upload(content, type.storageName(), type.contentType(), "patient-documents");
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload document", e);
        }
        if (fileUrl.isBlank()) {
            throw new ServiceUnavailableException("Envio de documento indisponível: armazenamento não configurado");
        }
        PatientDocument doc = PatientDocument.builder()
                .patientProfile(profile)
                .documentType(documentType)
                .documentLabel(documentLabel)
                .fileUrl(fileUrl)
                .fileName(file.getOriginalFilename())
                .build();
        return mapper.toDTO(documentRepository.save(doc), storagePort.resolveUrl(fileUrl));
    }
}

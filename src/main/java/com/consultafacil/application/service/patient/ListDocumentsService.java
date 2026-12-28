package com.consultafacil.application.service.patient;

import com.consultafacil.api.dto.patient.PatientDocumentResponseDTO;
import com.consultafacil.application.port.in.patient.ListDocumentsUseCase;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.port.out.StoragePort;
import com.consultafacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListDocumentsService implements ListDocumentsUseCase {

    private final PatientProfileFinder profileFinder;
    private final PatientDocumentRepositoryPort documentRepository;
    private final PatientDocumentMapper mapper;
    private final StoragePort storagePort;

    @Override
    @Transactional(readOnly = true)
    public List<PatientDocumentResponseDTO> execute(String userId) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        return documentRepository.findByPatientProfileId(profile.getId())
                .stream().map(d -> mapper.toDTO(d, storagePort.resolveUrl(d.getFileUrl()))).toList();
    }
}

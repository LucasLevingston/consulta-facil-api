package com.saudefacil.application.service.patient;

import com.saudefacil.application.port.in.patient.DeleteDocumentUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.PatientDocument;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeleteDocumentService implements DeleteDocumentUseCase {

    private final PatientProfileFinder profileFinder;
    private final PatientOwnershipGuard ownershipGuard;
    private final PatientDocumentRepositoryPort documentRepository;

    @Override
    @Transactional
    public void execute(String userId, String documentId) {
        PatientProfile profile = profileFinder.findOrThrow(userId);
        PatientDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("PatientDocument", documentId));
        ownershipGuard.assertOwnership(doc.getPatientProfile().getId(), profile.getId());
        // The stored file is kept together with the row.
        doc.archive(LocalDateTime.now());
        documentRepository.save(doc);
    }
}

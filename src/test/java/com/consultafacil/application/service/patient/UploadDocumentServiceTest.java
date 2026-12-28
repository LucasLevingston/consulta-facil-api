package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.ServiceUnavailableException;
import com.consultafacil.domain.entity.PatientDocument;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.DocumentType;
import com.consultafacil.domain.port.out.patient.PatientDocumentRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.consultafacil.domain.port.out.StoragePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UploadDocumentServiceTest {

    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock PatientDocumentRepositoryPort documentRepository;
    @Mock StoragePort storagePort;

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    UploadDocumentService service;

    @BeforeEach
    void setUp() {
        service = new UploadDocumentService(
                new PatientProfileFinder(patientProfileRepository), documentRepository, storagePort, new PatientDocumentMapper(),
                new com.consultafacil.core.security.FileContentValidator());
    }

    private PatientProfile profile(String profileId, String userId) {
        User user = User.builder().id(userId).build();
        return PatientProfile.builder().id(profileId).user(user).build();
    }

    @Test
    void uploadDocument_valid_savesToS3AndDb() throws Exception {
        PatientProfile p = profile("pat-1", "user-1");
        MockMultipartFile file = new MockMultipartFile("file", "rg.html", "text/html", JPEG);

        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(p));
        when(storagePort.upload(any(), any(), any(), eq("patient-documents")))
                .thenReturn("https://bucket.s3.region.amazonaws.com/patient-documents/uuid.jpg");
        when(storagePort.resolveUrl(any())).thenAnswer(inv -> inv.getArgument(0));
        when(documentRepository.save(any())).thenAnswer(inv -> {
            PatientDocument d = inv.getArgument(0);
            return PatientDocument.builder()
                    .id("doc-1").documentType(d.getDocumentType())
                    .fileUrl(d.getFileUrl()).fileName(d.getFileName())
                    .patientProfile(p).build();
        });

        var result = service.execute("user-1", file, DocumentType.RG, null);

        assertThat(result.id()).isEqualTo("doc-1");
        assertThat(result.documentType()).isEqualTo("RG");
        verify(storagePort).upload(any(), eq("upload.jpg"), eq("image/jpeg"), eq("patient-documents"));
    }

    @Test
    void uploadDocument_storageDisabled_failsWithoutSaving() {
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile("pat-1", "user-1")));
        when(storagePort.upload(any(), any(), any(), eq("patient-documents"))).thenReturn("");
        MockMultipartFile file = new MockMultipartFile("file", "rg.html", "text/html", JPEG);

        assertThatThrownBy(() -> service.execute("user-1", file, DocumentType.RG, null))
                .isInstanceOf(ServiceUnavailableException.class);
        verify(documentRepository, never()).save(any());
    }

    @Test
    void uploadDocument_unsupportedContent_isRejectedWithoutStoring() {
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile("pat-1", "user-1")));
        MockMultipartFile file = new MockMultipartFile("file", "rg.jpg", "image/jpeg", "<svg/>".getBytes());

        assertThatThrownBy(() -> service.execute("user-1", file, DocumentType.RG, null))
                .isInstanceOf(com.consultafacil.core.exception.BadRequestException.class);
        verify(storagePort, never()).upload(any(), any(), any(), any());
        verify(documentRepository, never()).save(any());
    }
}

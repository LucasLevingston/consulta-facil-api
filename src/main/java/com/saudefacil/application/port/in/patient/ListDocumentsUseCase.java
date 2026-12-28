package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.PatientDocumentResponseDTO;

import java.util.List;

public interface ListDocumentsUseCase {

    List<PatientDocumentResponseDTO> execute(String userId);
}

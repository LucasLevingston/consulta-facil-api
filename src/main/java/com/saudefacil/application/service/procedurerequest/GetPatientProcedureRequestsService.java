package com.saudefacil.application.service.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.application.port.in.procedurerequest.GetPatientProcedureRequestsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetPatientProcedureRequestsService implements GetPatientProcedureRequestsUseCase {

    private final ProcedureRequestRepositoryPort procedureRequestRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;

    @Transactional(readOnly = true)
    public List<ProcedureRequestResponseDTO> execute(String patientUserId) {
        String patientProfileId = patientProfileRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ResourceNotFoundException("PatientProfile not found for user: " + patientUserId))
                .getId();
        return procedureRequestRepository.findByPatientId(patientProfileId)
                .stream()
                .map(CreateProcedureRequestService::toResponseDTO)
                .toList();
    }
}

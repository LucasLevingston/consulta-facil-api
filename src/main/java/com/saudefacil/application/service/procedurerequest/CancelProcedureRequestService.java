package com.saudefacil.application.service.procedurerequest;

import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProcedureRequest;
import com.saudefacil.domain.enums.ProcedureRequestStatus;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.application.port.in.procedurerequest.CancelProcedureRequestUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelProcedureRequestService implements CancelProcedureRequestUseCase {

    private final ProcedureRequestRepositoryPort procedureRequestRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Transactional
    public ProcedureRequestResponseDTO execute(String requestId, String userId) {
        ProcedureRequest request = procedureRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("ProcedureRequest", requestId));

        boolean isPatient = patientProfileRepository.findByUserId(userId)
                .map(p -> p.getId().equals(request.getPatient().getId()))
                .orElse(false);

        boolean isProfessional = professionalProfileRepository.findByUserId(userId)
                .map(p -> p.getId().equals(request.getProfessional().getId()))
                .orElse(false);

        if (!isPatient && !isProfessional) {
            throw new BadRequestException("You are not authorized to cancel this procedure request");
        }

        if (request.getStatus() == ProcedureRequestStatus.COMPLETED
                || request.getStatus() == ProcedureRequestStatus.CANCELED) {
            throw new BadRequestException("Cannot cancel a request with status: " + request.getStatus());
        }

        request.setStatus(ProcedureRequestStatus.CANCELED);
        return CreateProcedureRequestService.toResponseDTO(procedureRequestRepository.save(request));
    }
}

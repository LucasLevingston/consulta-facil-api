package com.consultafacil.adapter.out.persistence.procedurerequest;

import com.consultafacil.domain.entity.ProcedureRequest;
import com.consultafacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.consultafacil.domain.repository.procedurerequest.ProcedureRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProcedureRequestRepositoryAdapter implements ProcedureRequestRepositoryPort {

    private final ProcedureRequestRepository procedureRequestRepository;

    @Override
    public ProcedureRequest save(ProcedureRequest request) {
        return procedureRequestRepository.save(request);
    }

    @Override
    public Optional<ProcedureRequest> findById(String id) {
        return procedureRequestRepository.findById(id);
    }

    @Override
    public Optional<ProcedureRequest> findByAppointmentId(String appointmentId) {
        return procedureRequestRepository.findByAppointmentId(appointmentId);
    }

    @Override
    public List<ProcedureRequest> findByPatientId(String patientId) {
        return procedureRequestRepository.findByPatientId(patientId);
    }

    @Override
    public List<ProcedureRequest> findByProfessionalId(String professionalId) {
        return procedureRequestRepository.findByProfessionalId(professionalId);
    }
}

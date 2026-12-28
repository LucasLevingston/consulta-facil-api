package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.appointment.PatientSummaryDTO;
import com.saudefacil.application.port.in.professional.profile.GetProfessionalPatientsUseCase;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetProfessionalPatientsService implements GetProfessionalPatientsUseCase {

    private final AppointmentRepositoryPort appointmentRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<PatientSummaryDTO> execute(String professionalId, String search, String sort, int page, int size) {
        String term = search == null ? "" : search.trim();
        Pageable pageable = PageRequest.of(page, size);
        Page<com.saudefacil.domain.PatientSummary> summaries = "name".equals(sort)
                ? appointmentRepository.findProfessionalPatientsByName(professionalId, term, pageable)
                : appointmentRepository.findProfessionalPatientsByRecent(professionalId, term, pageable);
        return summaries.map(ps -> new PatientSummaryDTO(ps.id(), ps.name(), ps.lastAppointment(), ps.totalAppointments()));
    }
}

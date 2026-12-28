package com.consultafacil.application.service.patient;

import com.consultafacil.application.port.in.patient.GetAllPatientsUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.PatientSummary;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GetAllPatientsService implements GetAllPatientsUseCase {

    private final PatientProfileRepositoryPort patientProfileRepository;
    private final PatientProfileMapper mapper;
    private final AppointmentRepositoryPort appointmentRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> execute(String search, Pageable pageable) {
        Pageable sorted = toEntitySort(pageable);
        String term = search == null ? "" : search.trim();
        var patients = term.isEmpty()
                ? patientProfileRepository.findAll(sorted)
                : patientProfileRepository.search(term, sorted);
        Map<String, PatientSummary> history = appointmentHistory(
                patients.getContent().stream().map(pp -> pp.getUser().getId()).toList());
        return patients.map(pp -> {
            Map<String, Object> response = new HashMap<>(mapper.toResponseMap(pp.getUser(), pp));
            // The site renders this list with the same card as the professional's patient list.
            PatientSummary summary = history.get(pp.getUser().getId());
            response.put("lastAppointment", summary == null ? null : summary.lastAppointment());
            response.put("totalAppointments", summary == null ? 0L : summary.totalAppointments());
            return response;
        });
    }

    private Map<String, PatientSummary> appointmentHistory(List<String> userIds) {
        if (userIds.isEmpty()) return Map.of();
        return appointmentRepository.summarizeByPatientUserIds(userIds).stream()
                .collect(Collectors.toMap(PatientSummary::id, Function.identity()));
    }

    /** The response lists user fields at the top level, so clients sort by those names. */
    private Pageable toEntitySort(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) return pageable;
        List<Sort.Order> orders = pageable.getSort().stream()
                // "recent" is the site's default option: newest registrations first.
                .map(order -> "recent".equals(order.getProperty())
                        ? Sort.Order.desc("user.createdAt")
                        : order.withProperty(entityProperty(order.getProperty())))
                .toList();
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }

    private String entityProperty(String property) {
        return switch (property) {
            case "name", "user.name" -> "user.name";
            case "email", "user.email" -> "user.email";
            case "birthDate", "user.birthDate" -> "user.birthDate";
            case "createdAt", "user.createdAt" -> "user.createdAt";
            case "updatedAt", "user.updatedAt" -> "user.updatedAt";
            case "id", "occupation" -> property;
            default -> throw new BadRequestException("Unknown sort field: " + property);
        };
    }
}

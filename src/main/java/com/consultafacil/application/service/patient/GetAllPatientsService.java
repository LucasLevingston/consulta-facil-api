package com.consultafacil.application.service.patient;

import com.consultafacil.application.port.in.patient.GetAllPatientsUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GetAllPatientsService implements GetAllPatientsUseCase {

    private final PatientProfileRepositoryPort patientProfileRepository;
    private final PatientProfileMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> execute(String search, Pageable pageable) {
        Pageable sorted = toEntitySort(pageable);
        String term = search == null ? "" : search.trim();
        var patients = term.isEmpty()
                ? patientProfileRepository.findAll(sorted)
                : patientProfileRepository.search(term, sorted);
        return patients.map(pp -> mapper.toResponseMap(pp.getUser(), pp));
    }

    /** The response lists user fields at the top level, so clients sort by those names. */
    private Pageable toEntitySort(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) return pageable;
        List<Sort.Order> orders = pageable.getSort().stream()
                .map(order -> order.withProperty(entityProperty(order.getProperty())))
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

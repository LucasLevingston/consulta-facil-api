package com.saudefacil.application.service.professional.profile;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.GetAllProfessionalsUseCase;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class GetAllProfessionalsService implements GetAllProfessionalsUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalProfileSummaryMapper summaryMapper;

    @Override
    public Page<ProfessionalResponseDTO> execute(String profession, String specialty, String name,
                                                 String serviceTitle, String state, Pageable pageable) {
        String profParam = resolveEnumName(ProfessionalType.class, profession);
        String specParam = resolveEnumName(Specialty.class, specialty);
        String nameParam = (name != null && !name.isBlank()) ? name : "";
        String serviceParam = Objects.toString(serviceTitle, "").trim();
        String stateParam = Objects.toString(state, "").trim();
        return professionalProfileRepository
                .findActiveWithFilters(profParam, specParam, nameParam, serviceParam, stateParam, toColumnSort(pageable))
                .map(summaryMapper::toListSummaryDTO);
    }

    /**
     * The listing is a native query: the sort is appended to the SQL, so it must name real columns.
     * Ties end on id, so the same professional is never repeated or skipped between pages.
     */
    private Pageable toColumnSort(Pageable pageable) {
        List<Sort.Order> orders = new ArrayList<>(pageable.getSort().stream()
                .map(order -> order.withProperty(column(order.getProperty())))
                .toList());
        if (orders.stream().noneMatch(order -> "id".equals(order.getProperty()))) {
            orders.add(Sort.Order.asc("id"));
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }

    private String column(String property) {
        return switch (property) {
            case "name" -> "u.name";
            case "consultationPrice" -> "consultation_price";
            case "id", "specialty", "city", "state" -> property;
            default -> throw new BadRequestException("Unknown sort field: " + property);
        };
    }

    private <T extends Enum<T>> String resolveEnumName(Class<T> enumClass, String value) {
        if (value == null || value.isBlank()) return "";
        try {
            return Enum.valueOf(enumClass, value.toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}

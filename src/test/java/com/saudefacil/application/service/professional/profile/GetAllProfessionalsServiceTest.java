package com.saudefacil.application.service.professional.profile;

import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetAllProfessionalsServiceTest {

    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;

    GetAllProfessionalsService service;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("u-1").name("Dra. Ana").email("ana@e.com")
                .password("x").role(UserRole.PROFESSIONAL).build();

        profile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(user)
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-12345")
                .status(ProfessionalProfileStatus.ACTIVE)
                .build();

        ProfessionalRatingCalculator ratingCalculator = new ProfessionalRatingCalculator();
        ProfessionalConsultationCountCalculator consultationCountCalculator = new ProfessionalConsultationCountCalculator();
        service = new GetAllProfessionalsService(professionalProfileRepository,
                new ProfessionalProfileSummaryMapper(ratingCalculator, consultationCountCalculator));
    }

    @Test
    void execute_delegatesWithNormalizedParams() {
        var pageable = PageRequest.of(0, 10, Sort.by("id"));
        when(professionalProfileRepository.findActiveWithFilters("", "cardio", "", "Botox", "SP", pageable))
                .thenReturn(new PageImpl<>(List.of(profile)));

        var result = service.execute(null, "cardio", null, " Botox ", "SP", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void execute_unsorted_isOrderedByIdSoPagesAreStable() {
        when(professionalProfileRepository.findActiveWithFilters(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(profile)));

        service.execute(null, null, null, null, null, PageRequest.of(2, 5));

        ArgumentCaptor<Pageable> sent = ArgumentCaptor.forClass(Pageable.class);
        verify(professionalProfileRepository).findActiveWithFilters(any(), any(), any(), any(), any(), sent.capture());
        assertThat(sent.getValue().getPageNumber()).isEqualTo(2);
        assertThat(sent.getValue().getPageSize()).isEqualTo(5);
        assertThat(sent.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Test
    void execute_sortedByName_breaksTiesOnId() {
        when(professionalProfileRepository.findActiveWithFilters(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(profile)));

        service.execute(null, null, null, null, null,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "name")));

        ArgumentCaptor<Pageable> sent = ArgumentCaptor.forClass(Pageable.class);
        verify(professionalProfileRepository).findActiveWithFilters(any(), any(), any(), any(), any(), sent.capture());
        assertThat(sent.getValue().getSort()).isEqualTo(
                Sort.by(Sort.Order.desc("u.name"), Sort.Order.asc("id")));
    }

    @Test
    void execute_sortedByIdAlready_doesNotAddTiebreakTwice() {
        when(professionalProfileRepository.findActiveWithFilters(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(profile)));

        service.execute(null, null, null, null, null,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id")));

        ArgumentCaptor<Pageable> sent = ArgumentCaptor.forClass(Pageable.class);
        verify(professionalProfileRepository).findActiveWithFilters(any(), any(), any(), any(), any(), sent.capture());
        assertThat(sent.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "id"));
    }
}

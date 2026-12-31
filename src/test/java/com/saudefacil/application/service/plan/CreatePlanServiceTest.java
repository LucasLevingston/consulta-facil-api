package com.saudefacil.application.service.plan;

import com.saudefacil.api.dto.plan.CreatePlanDTO;
import com.saudefacil.api.dto.plan.PlanResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreatePlanServiceTest {

    @Mock PlanRepositoryPort planRepository;

    CreatePlanService service;

    @BeforeEach
    void setUp() {
        service = new CreatePlanService(planRepository, new PlanMapper());
        lenient().when(planRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_savesAndReturnsDTO() {
        CreatePlanDTO dto = new CreatePlanDTO();
        dto.setSlug("pro-anual");
        dto.setName("Pro Anual");
        dto.setDescription("Anual");
        dto.setTier("PRO");
        dto.setBillingPeriod(BillingPeriod.ANNUAL);
        dto.setPrice(new BigDecimal("1349.80"));
        dto.setFrequency(12);
        dto.setFrequencyType("months");
        dto.setFeatures(List.of("Agenda online", "Telemedicina"));
        dto.setDisplayOrder(6);

        PlanResponseDTO result = service.execute(dto);

        verify(planRepository).save(any());
        assertThat(result.getSlug()).isEqualTo("pro-anual");
        assertThat(result.getFeatures()).containsExactly("Agenda online", "Telemedicina");
    }

    @Test
    void execute_featuresStoredAsCommaSeparated() {
        CreatePlanDTO dto = new CreatePlanDTO();
        dto.setSlug("test"); dto.setName("Test"); dto.setTier("STARTER");
        dto.setBillingPeriod(BillingPeriod.MONTHLY);
        dto.setPrice(BigDecimal.TEN);
        dto.setFrequency(1); dto.setFrequencyType("months");
        dto.setFeatures(List.of("A", "B", "C"));
        dto.setDisplayOrder(1);

        PlanResponseDTO result = service.execute(dto);
        assertThat(result.getFeatures()).containsExactly("A", "B", "C");
    }

    @Test
    void execute_nullFeatures_returnsEmptyList() {
        CreatePlanDTO dto = new CreatePlanDTO();
        dto.setSlug("nofeature"); dto.setName("NoFeature"); dto.setTier("STARTER");
        dto.setBillingPeriod(BillingPeriod.MONTHLY);
        dto.setPrice(BigDecimal.TEN);
        dto.setFrequency(1); dto.setFrequencyType("months");
        dto.setFeatures(null);
        dto.setDisplayOrder(0);

        PlanResponseDTO result = service.execute(dto);
        assertThat(result.getFeatures()).isEmpty();
    }

    @Test
    void execute_unknownTier_isRejectedInPtBrAndNotSaved() {
        CreatePlanDTO dto = new CreatePlanDTO();
        dto.setSlug("enterprise"); dto.setName("Enterprise"); dto.setTier("ENTERPRISE");
        dto.setBillingPeriod(BillingPeriod.MONTHLY);
        dto.setPrice(BigDecimal.TEN);

        assertThatThrownBy(() -> service.execute(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Tier inválido: 'ENTERPRISE'");
        verify(planRepository, never()).save(any());
    }

    @Test
    void execute_tierWithSpacesAndLowerCase_isStoredNormalizedAsPro() {
        CreatePlanDTO dto = new CreatePlanDTO();
        dto.setSlug("pro-trimmed"); dto.setName("Pro"); dto.setTier(" pro ");
        dto.setBillingPeriod(BillingPeriod.MONTHLY);
        dto.setPrice(BigDecimal.TEN);

        service.execute(dto);

        verify(planRepository).save(argThat(p -> "PRO".equals(p.getTier())));
    }
}

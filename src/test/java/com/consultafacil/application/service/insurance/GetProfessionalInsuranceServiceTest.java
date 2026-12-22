package com.consultafacil.application.service.insurance;

import com.consultafacil.api.dto.insurance.HealthInsurancePlanDTO;
import com.consultafacil.api.dto.insurance.ProfessionalInsuranceDTO;
import com.consultafacil.domain.entity.HealthInsurancePlan;
import com.consultafacil.domain.entity.ProfessionalInsuranceAccepted;
import com.consultafacil.domain.port.out.insurance.ProfessionalInsuranceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProfessionalInsuranceServiceTest {

    @Mock
    ProfessionalInsuranceRepositoryPort professionalInsuranceRepository;

    GetProfessionalInsuranceService service;

    @BeforeEach
    void setUp() {
        service = new GetProfessionalInsuranceService(professionalInsuranceRepository);
    }

    @Test
    void execute_returnsListOfInsurances_whenProfessionalHasInsurances() {
        HealthInsurancePlan plan = HealthInsurancePlan.builder()
                .id("plan-1")
                .name("Amil")
                .code("AMIL")
                .active(true)
                .build();

        ProfessionalInsuranceAccepted insurance = ProfessionalInsuranceAccepted.builder()
                .professionalId("prof-1")
                .planId("plan-1")
                .plan(plan)
                .notes("Accepted for consultations")
                .build();

        when(professionalInsuranceRepository.findByProfessionalId("prof-1"))
                .thenReturn(List.of(insurance));

        List<ProfessionalInsuranceDTO> result = service.execute("prof-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).plan().name()).isEqualTo("Amil");
        assertThat(result.get(0).plan().code()).isEqualTo("AMIL");
        assertThat(result.get(0).notes()).isEqualTo("Accepted for consultations");

        verify(professionalInsuranceRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_returnsEmptyList_whenProfessionalHasNoInsurances() {
        when(professionalInsuranceRepository.findByProfessionalId("prof-1"))
                .thenReturn(Collections.emptyList());

        List<ProfessionalInsuranceDTO> result = service.execute("prof-1");

        assertThat(result).isEmpty();
        verify(professionalInsuranceRepository).findByProfessionalId("prof-1");
    }

    @Test
    void execute_mapsNullPlanToNull_whenPlanIsNull() {
        ProfessionalInsuranceAccepted insurance = ProfessionalInsuranceAccepted.builder()
                .professionalId("prof-1")
                .planId("plan-1")
                .plan(null)
                .notes("Some notes")
                .build();

        when(professionalInsuranceRepository.findByProfessionalId("prof-1"))
                .thenReturn(List.of(insurance));

        List<ProfessionalInsuranceDTO> result = service.execute("prof-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).plan()).isNull();
        assertThat(result.get(0).notes()).isEqualTo("Some notes");
    }

    @Test
    void execute_returnsManyInsurances_whenProfessionalHasMultiple() {
        HealthInsurancePlan plan1 = HealthInsurancePlan.builder()
                .id("plan-1").name("Amil").code("AMIL").active(true).build();
        HealthInsurancePlan plan2 = HealthInsurancePlan.builder()
                .id("plan-2").name("Bradesco").code("BRAD").active(true).build();

        ProfessionalInsuranceAccepted insurance1 = ProfessionalInsuranceAccepted.builder()
                .professionalId("prof-1").planId("plan-1").plan(plan1)
                .notes("Accepted")
                .build();

        ProfessionalInsuranceAccepted insurance2 = ProfessionalInsuranceAccepted.builder()
                .professionalId("prof-1").planId("plan-2").plan(plan2)
                .notes("Pending verification")
                .build();

        when(professionalInsuranceRepository.findByProfessionalId("prof-1"))
                .thenReturn(List.of(insurance1, insurance2));

        List<ProfessionalInsuranceDTO> result = service.execute("prof-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).plan().name()).isEqualTo("Amil");
        assertThat(result.get(1).plan().name()).isEqualTo("Bradesco");
        assertThat(result.get(0).notes()).isEqualTo("Accepted");
        assertThat(result.get(1).notes()).isEqualTo("Pending verification");
    }
}

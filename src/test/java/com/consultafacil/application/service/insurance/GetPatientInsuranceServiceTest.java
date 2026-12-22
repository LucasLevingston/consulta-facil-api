package com.consultafacil.application.service.insurance;

import com.consultafacil.api.dto.insurance.HealthInsurancePlanDTO;
import com.consultafacil.api.dto.insurance.PatientInsuranceDTO;
import com.consultafacil.domain.entity.HealthInsurancePlan;
import com.consultafacil.domain.entity.PatientInsurance;
import com.consultafacil.domain.port.out.insurance.PatientInsuranceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPatientInsuranceServiceTest {

    @Mock
    PatientInsuranceRepositoryPort patientInsuranceRepository;

    GetPatientInsuranceService service;

    @BeforeEach
    void setUp() {
        service = new GetPatientInsuranceService(patientInsuranceRepository);
    }

    @Test
    void execute_returnsListOfInsurances_whenPatientHasInsurances() {
        HealthInsurancePlan plan = HealthInsurancePlan.builder()
                .id("plan-1")
                .name("Amil")
                .code("AMIL")
                .active(true)
                .build();

        PatientInsurance insurance = PatientInsurance.builder()
                .id("ins-1")
                .patientId("patient-1")
                .plan(plan)
                .memberNumber("12345678")
                .holderName("João da Silva")
                .validUntil(LocalDate.of(2026, 12, 31))
                .build();

        when(patientInsuranceRepository.findByPatientId("patient-1"))
                .thenReturn(List.of(insurance));

        List<PatientInsuranceDTO> result = service.execute("patient-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("ins-1");
        assertThat(result.get(0).memberNumber()).isEqualTo("12345678");
        assertThat(result.get(0).holderName()).isEqualTo("João da Silva");
        assertThat(result.get(0).plan().name()).isEqualTo("Amil");
        assertThat(result.get(0).plan().code()).isEqualTo("AMIL");
        assertThat(result.get(0).validUntil()).isEqualTo(LocalDate.of(2026, 12, 31));

        verify(patientInsuranceRepository).findByPatientId("patient-1");
    }

    @Test
    void execute_returnsEmptyList_whenPatientHasNoInsurances() {
        when(patientInsuranceRepository.findByPatientId("patient-1"))
                .thenReturn(Collections.emptyList());

        List<PatientInsuranceDTO> result = service.execute("patient-1");

        assertThat(result).isEmpty();
        verify(patientInsuranceRepository).findByPatientId("patient-1");
    }

    @Test
    void execute_mapsNullPlanToNull_whenPlanIsNull() {
        PatientInsurance insurance = PatientInsurance.builder()
                .id("ins-1")
                .patientId("patient-1")
                .plan(null)
                .memberNumber("12345678")
                .holderName("João da Silva")
                .validUntil(LocalDate.of(2026, 12, 31))
                .build();

        when(patientInsuranceRepository.findByPatientId("patient-1"))
                .thenReturn(List.of(insurance));

        List<PatientInsuranceDTO> result = service.execute("patient-1");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("ins-1");
        assertThat(result.get(0).plan()).isNull();
        assertThat(result.get(0).memberNumber()).isEqualTo("12345678");
    }

    @Test
    void execute_returnsManyInsurances_whenPatientHasMultiple() {
        HealthInsurancePlan plan1 = HealthInsurancePlan.builder()
                .id("plan-1").name("Amil").code("AMIL").active(true).build();
        HealthInsurancePlan plan2 = HealthInsurancePlan.builder()
                .id("plan-2").name("Bradesco").code("BRAD").active(true).build();

        PatientInsurance insurance1 = PatientInsurance.builder()
                .id("ins-1").patientId("patient-1").plan(plan1)
                .memberNumber("12345").holderName("João").validUntil(LocalDate.of(2026, 12, 31))
                .build();

        PatientInsurance insurance2 = PatientInsurance.builder()
                .id("ins-2").patientId("patient-1").plan(plan2)
                .memberNumber("67890").holderName("João").validUntil(LocalDate.of(2027, 6, 30))
                .build();

        when(patientInsuranceRepository.findByPatientId("patient-1"))
                .thenReturn(List.of(insurance1, insurance2));

        List<PatientInsuranceDTO> result = service.execute("patient-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).plan().name()).isEqualTo("Amil");
        assertThat(result.get(1).plan().name()).isEqualTo("Bradesco");
    }
}

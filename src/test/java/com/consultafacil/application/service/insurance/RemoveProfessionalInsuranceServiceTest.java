package com.consultafacil.application.service.insurance;

import com.consultafacil.domain.port.out.insurance.ProfessionalInsuranceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RemoveProfessionalInsuranceServiceTest {

    @Mock
    ProfessionalInsuranceRepositoryPort professionalInsuranceRepository;

    RemoveProfessionalInsuranceService service;

    @BeforeEach
    void setUp() {
        service = new RemoveProfessionalInsuranceService(professionalInsuranceRepository);
    }

    @Test
    void execute_callsRepositoryDelete_withCorrectIds() {
        service.execute("prof-1", "plan-1");

        verify(professionalInsuranceRepository).deleteByProfessionalIdAndPlanId("prof-1", "plan-1");
    }

    @Test
    void execute_callsRepositoryDelete_withDifferentProfessionalId() {
        service.execute("prof-999", "plan-5");

        verify(professionalInsuranceRepository).deleteByProfessionalIdAndPlanId("prof-999", "plan-5");
    }

    @Test
    void execute_callsRepositoryDelete_withNullValues() {
        service.execute(null, null);

        verify(professionalInsuranceRepository).deleteByProfessionalIdAndPlanId(null, null);
    }

    @Test
    void execute_callsRepositoryDelete_withMultipleCalls() {
        service.execute("prof-1", "plan-1");
        service.execute("prof-2", "plan-2");

        verify(professionalInsuranceRepository).deleteByProfessionalIdAndPlanId("prof-1", "plan-1");
        verify(professionalInsuranceRepository).deleteByProfessionalIdAndPlanId("prof-2", "plan-2");
    }
}

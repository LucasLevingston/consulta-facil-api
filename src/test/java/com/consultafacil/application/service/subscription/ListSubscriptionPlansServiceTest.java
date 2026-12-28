package com.consultafacil.application.service.subscription;

import com.consultafacil.api.dto.subscription.SubscriptionPlanInfoDTO;
import com.consultafacil.domain.entity.Plan;
import com.consultafacil.domain.enums.BillingPeriod;
import com.consultafacil.domain.enums.SubscriptionPlan;
import com.consultafacil.domain.port.out.plan.PlanRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListSubscriptionPlansServiceTest {

    @Mock PlanRepositoryPort planRepository;

    @InjectMocks ListSubscriptionPlansService service;

    private Plan.PlanBuilder plan(String slug, String tier, String price) {
        return Plan.builder().slug(slug).name(slug).tier(tier).price(new BigDecimal(price))
                .billingPeriod(BillingPeriod.MONTHLY);
    }

    @Test
    void execute_returnsThePricesAndLimitsOfTheRegisteredPlans() {
        when(planRepository.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(
                plan("free", "FREE", "0.00").maxAppointments(15).features("Agenda online,Perfil").build(),
                plan("clinic", "CLINIC", "12.34").features("A; B").build()));

        List<SubscriptionPlanInfoDTO> plans = service.execute();

        assertThat(plans).extracting(SubscriptionPlanInfoDTO::getPlan)
                .containsExactly(SubscriptionPlan.FREE, SubscriptionPlan.CLINIC);
        assertThat(plans).extracting(SubscriptionPlanInfoDTO::getMonthlyPrice)
                .containsExactly(new BigDecimal("0.00"), new BigDecimal("12.34"));
        assertThat(plans).extracting(SubscriptionPlanInfoDTO::getMaxAppointmentsPerMonth)
                .containsExactly(15, -1);
        assertThat(plans).extracting(SubscriptionPlanInfoDTO::getTier).containsExactly("FREE", "CLINIC");
        assertThat(plans.get(1).getFeatures()).containsExactly("A", "B");
    }

    @Test
    void execute_leavesOutNonMonthlyPlansAndToleratesMissingFeatures() {
        when(planRepository.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(
                plan("yearly", "PRO", "1.00").billingPeriod(BillingPeriod.ANNUAL).build(),
                plan("pro", "PRO", "2.00").build()));

        List<SubscriptionPlanInfoDTO> plans = service.execute();

        assertThat(plans).singleElement().satisfies(info -> {
            assertThat(info.getName()).isEqualTo("pro");
            assertThat(info.getFeatures()).isEmpty();
        });
    }
}

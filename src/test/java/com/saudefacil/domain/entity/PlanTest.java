package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.BillingPeriod;
import com.saudefacil.domain.enums.PlanStatus;
import com.saudefacil.domain.enums.SubscriptionPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlanTest {

    @Test
    void durationDays_monthly_returns30() {
        Plan monthly = Plan.builder().id("plan-pro-m").slug("monthly").name("Pro Mensal")
                .tier("PRO").billingPeriod(BillingPeriod.MONTHLY).price(new BigDecimal("149.90"))
                .frequency(1).frequencyType("months").status(PlanStatus.ACTIVE).displayOrder(4).build();
        assertThat(monthly.durationDays()).isEqualTo(30);
    }

    @Test
    void durationDays_annual_returns365() {
        Plan annual = Plan.builder().id("a").slug("yearly").name("Anual").tier("PRO")
                .billingPeriod(BillingPeriod.ANNUAL).price(BigDecimal.TEN)
                .frequency(12).frequencyType("months").status(PlanStatus.ACTIVE).displayOrder(1).build();
        assertThat(annual.durationDays()).isEqualTo(365);
    }

    @Test
    void durationDays_semiannual_returns180() {
        Plan semi = Plan.builder().id("s").slug("semi").name("Semi").tier("PRO")
                .billingPeriod(BillingPeriod.SEMIANNUAL).price(BigDecimal.TEN)
                .frequency(6).frequencyType("months").status(PlanStatus.ACTIVE).displayOrder(2).build();
        assertThat(semi.durationDays()).isEqualTo(180);
    }

    @Test
    void subscriptionPlan_starterTier_mapsToStarter() {
        Plan starter = Plan.builder().slug("starter").name("Starter").tier("STARTER").build();
        assertThat(starter.subscriptionPlan()).isEqualTo(SubscriptionPlan.STARTER);
    }

    @Test
    void subscriptionPlan_proTier_mapsToProfessional() {
        Plan pro = Plan.builder().slug("pro").name("Pro").tier("PRO").build();
        assertThat(pro.subscriptionPlan()).isEqualTo(SubscriptionPlan.PROFESSIONAL);
    }

    @Test
    void subscriptionPlan_freeAndClinicTiers_mapToThemselves() {
        assertThat(Plan.builder().slug("free").name("Gratuito").tier("FREE").build().subscriptionPlan())
                .isEqualTo(SubscriptionPlan.FREE);
        assertThat(Plan.builder().slug("clinic").name("Clínica").tier("CLINIC").build().subscriptionPlan())
                .isEqualTo(SubscriptionPlan.CLINIC);
    }

    @Test
    void subscriptionPlan_unknownTier_throwsInsteadOfGrantingProfessional() {
        Plan legacy = Plan.builder().slug("enterprise-monthly").name("Enterprise").tier("ENTERPRISE").build();
        assertThatThrownBy(legacy::subscriptionPlan)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("enterprise-monthly")
                .hasMessageContaining("ENTERPRISE");
    }

    @Test
    void isKnownTier_acceptsCatalogTiersIgnoringCaseAndSpaces() {
        assertThat(Plan.isKnownTier("FREE")).isTrue();
        assertThat(Plan.isKnownTier("starter")).isTrue();
        assertThat(Plan.isKnownTier(" pro ")).isTrue();
        assertThat(Plan.isKnownTier("CLINIC")).isTrue();
    }

    @Test
    void isKnownTier_rejectsLegacyAndUnknownTiers() {
        assertThat(Plan.isKnownTier("BASIC")).isFalse();
        assertThat(Plan.isKnownTier("ENTERPRISE")).isFalse();
        assertThat(Plan.isKnownTier("PROFESSIONAL")).isFalse();
        assertThat(Plan.isKnownTier("")).isFalse();
        assertThat(Plan.isKnownTier(null)).isFalse();
    }
}

package com.saudefacil.application.service.analytics;

import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.api.dto.analytics.KpiDTO;
import com.saudefacil.api.dto.analytics.UserAnalyticsDTO;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.analytics.UserAnalyticsPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAnalyticsServiceTest {

    @Mock UserAnalyticsPort repo;

    Clock clock = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneId.of("America/Fortaleza"));
    UserAnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new UserAnalyticsService(repo, clock);
        when(repo.count()).thenReturn(20L);
        when(repo.countByRole(UserRole.PATIENT)).thenReturn(15L);
        when(repo.countByRole(UserRole.PROFESSIONAL)).thenReturn(4L);
        when(repo.countNewSince(any())).thenReturn(3L);
        when(repo.growthByMonth(any())).thenReturn(List.of());
        when(repo.groupByRole()).thenReturn(List.of());
    }

    @Test
    void execute_buildsKpisPerRoleAndNewUsersThisMonth() {
        UserAnalyticsDTO result = service.getUserAnalytics(AnalyticsPeriod.LAST_12_MONTHS);

        assertThat(result.kpis()).extracting(KpiDTO::label)
                .containsExactly("Total de Usuários", "Pacientes", "Profissionais", "Novos este Mês");
        assertThat(result.kpis()).extracting(kpi -> kpi.value().longValue())
                .containsExactly(20L, 15L, 4L, 3L);
    }

    @Test
    void execute_countsNewUsersFromTheStartOfTheCurrentMonth() {
        service.getUserAnalytics(AnalyticsPeriod.LAST_12_MONTHS);

        ArgumentCaptor<LocalDateTime> since = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(repo).countNewSince(since.capture());
        assertThat(since.getValue()).isEqualTo(LocalDateTime.of(2026, 6, 1, 0, 0));
    }

    @Test
    void execute_monthBoundaryFollowsBusinessDayNotServerDay() {
        // 2027-01-01 01:30Z is still 2026-12-31 22:30 in Fortaleza: the month is December.
        UserAnalyticsService atYearEnd = new UserAnalyticsService(repo,
                Clock.fixed(Instant.parse("2027-01-01T01:30:00Z"), ZoneId.of("America/Fortaleza")));

        atYearEnd.getUserAnalytics(AnalyticsPeriod.LAST_12_MONTHS);

        ArgumentCaptor<LocalDateTime> since = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(repo).countNewSince(since.capture());
        assertThat(since.getValue()).isEqualTo(LocalDateTime.of(2026, 12, 1, 0, 0));
    }

    @Test
    void execute_mapsGrowthSeriesAndRoleBreakdown() {
        when(repo.growthByMonth(any())).thenReturn(List.<Object[]>of(
                new Object[]{2026, 9, 5L},
                new Object[]{2026, 10, 7L}));
        when(repo.groupByRole()).thenReturn(List.<Object[]>of(
                new Object[]{UserRole.PATIENT, 15L},
                new Object[]{UserRole.PROFESSIONAL, 5L}));

        UserAnalyticsDTO result = service.getUserAnalytics(AnalyticsPeriod.LAST_12_MONTHS);

        assertThat(result.growthSeries()).extracting(p -> p.label()).containsExactly("09/2026", "10/2026");
        assertThat(result.growthSeries().get(1).value()).isEqualByComparingTo("7");
        assertThat(result.roleBreakdown()).extracting(b -> b.label()).containsExactly("PATIENT", "PROFESSIONAL");
        assertThat(result.roleBreakdown().get(0).percentage()).isEqualByComparingTo("75.0");
    }
}

package com.saudefacil.application.service.analytics;

import com.saudefacil.api.dto.analytics.BreakdownDTO;
import com.saudefacil.api.dto.analytics.KpiDTO;
import com.saudefacil.api.dto.analytics.TimeSeriesDTO;
import com.saudefacil.api.dto.analytics.UserAnalyticsDTO;
import com.saudefacil.application.port.in.analytics.UserAnalyticsUseCase;
import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.analytics.UserAnalyticsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserAnalyticsService implements UserAnalyticsUseCase {

    private final UserAnalyticsPort repo;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public UserAnalyticsDTO getUserAnalytics(AnalyticsPeriod period) {
        // Business clock: the month boundary must follow the business calendar, not the server's.
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime since = period.startFrom(now);
        LocalDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay();

        long total = repo.count();
        long patients = repo.countByRole(UserRole.PATIENT);
        long professionals = repo.countByRole(UserRole.PROFESSIONAL);
        long newThisMonth = repo.countNewSince(startOfMonth);

        List<KpiDTO> kpis = List.of(
                KpiDTO.count("Total de Usuários", total),
                KpiDTO.count("Pacientes", patients),
                KpiDTO.count("Profissionais", professionals),
                KpiDTO.count("Novos este Mês", newThisMonth)
        );

        List<TimeSeriesDTO> growthSeries = repo.growthByMonth(since).stream()
                .map(r -> new TimeSeriesDTO(
                        formatMonthLabel((Number) r[0], (Number) r[1]),
                        BigDecimal.valueOf(((Number) r[2]).longValue())
                )).toList();

        List<BreakdownDTO> roleBreakdown = BreakdownDTO.from(repo.groupByRole());

        return new UserAnalyticsDTO(kpis, growthSeries, roleBreakdown);
    }

    private String formatMonthLabel(Number year, Number month) {
        return String.format("%02d/%d", month.intValue(), year.intValue());
    }
}

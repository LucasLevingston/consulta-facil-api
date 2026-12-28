package com.consultafacil.application.service.analytics;

import com.consultafacil.api.dto.analytics.BreakdownDTO;
import com.consultafacil.api.dto.analytics.KpiDTO;
import com.consultafacil.api.dto.analytics.ReferralAnalyticsDTO;
import com.consultafacil.api.dto.analytics.TimeSeriesDTO;
import com.consultafacil.application.port.in.analytics.ReferralAnalyticsUseCase;
import com.consultafacil.domain.enums.AnalyticsPeriod;
import com.consultafacil.domain.port.out.analytics.ReferralAnalyticsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReferralAnalyticsService implements ReferralAnalyticsUseCase {

    private final ReferralAnalyticsPort repo;

    @Override
    @Transactional(readOnly = true)
    public ReferralAnalyticsDTO getReferralAnalytics(AnalyticsPeriod period) {
        LocalDateTime since = period.startFrom(LocalDateTime.now());

        long total = repo.count();
        long availableCommissions = repo.countAvailableCommissions();
        BigDecimal commissionTotal = coalesce(repo.sumCommissions());

        List<KpiDTO> kpis = List.of(
                KpiDTO.count("Total de Indicações", total),
                KpiDTO.count("Comissões Disponíveis", availableCommissions),
                KpiDTO.currency("Total em Comissões", commissionTotal)
        );

        List<TimeSeriesDTO> referralSeries = repo.countByMonth(since).stream()
                .map(r -> new TimeSeriesDTO(
                        formatMonthLabel((Number) r[0], (Number) r[1]),
                        BigDecimal.valueOf(((Number) r[2]).longValue())
                )).toList();

        List<BreakdownDTO> statusBreakdown = BreakdownDTO.from(repo.groupByStatus());

        return new ReferralAnalyticsDTO(kpis, referralSeries, statusBreakdown);
    }

    private BigDecimal coalesce(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String formatMonthLabel(Number year, Number month) {
        return String.format("%02d/%d", month.intValue(), year.intValue());
    }
}

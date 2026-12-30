package com.saudefacil.application.service.analytics.professional;

import com.saudefacil.api.dto.analytics.professional.ProfessionalAnalyticsDTO;
import com.saudefacil.application.port.in.analytics.GetProfessionalAnalyticsUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.AnalyticsPeriod;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GetProfessionalAnalyticsService implements GetProfessionalAnalyticsUseCase {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final ProfessionalRevenueCalculator revenueCalculator;
    private final ProfessionalAppointmentStatsCalculator appointmentStatsCalculator;
    private final ProfessionalRatingStatsCalculator ratingStatsCalculator;
    private final ProfessionalTopServicesCalculator topServicesCalculator;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ProfessionalAnalyticsDTO execute(String userId, String periodCode) {
        AnalyticsPeriod period = AnalyticsPeriod.fromCode(periodCode)
                .orElseThrow(() -> new BadRequestException("Período inválido: " + periodCode + ". Use 30d, 90d ou 12m."));
        ProfessionalProfile profile = professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", userId));

        // Appointments are stored in business local time, so the window end must be business now.
        LocalDateTime to = LocalDateTime.now(clock);
        LocalDateTime from = period.startFrom(to);
        List<Appointment> appointments =
                appointmentRepository.findByProfessionalIdAndScheduledAtBetween(profile.getId(), from, to);

        return new ProfessionalAnalyticsDTO(
                period.getCode(),
                from,
                to,
                revenueCalculator.calculate(appointments, YearMonth.from(from), YearMonth.from(to)),
                appointmentStatsCalculator.calculate(appointments),
                ratingStatsCalculator.calculate(appointments),
                topServicesCalculator.calculate(appointments));
    }
}

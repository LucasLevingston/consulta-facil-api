package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalRatingDTO;
import com.saudefacil.application.port.in.professional.profile.GetProfessionalRatingsUseCase;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetProfessionalRatingsService implements GetProfessionalRatingsUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final RatingDistributionBuilder ratingDistributionBuilder;

    @Override
    @Transactional(readOnly = true)
    public ProfessionalRatingDTO execute(String professionalId) {
        Double average = appointmentRepository.findAverageRatingByProfessionalId(professionalId);
        List<Object[]> rows = appointmentRepository.findRatingDistributionByProfessionalId(professionalId);
        return ratingDistributionBuilder.build(average, rows);
    }
}

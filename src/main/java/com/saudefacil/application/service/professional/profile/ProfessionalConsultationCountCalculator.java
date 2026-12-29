package com.saudefacil.application.service.professional.profile;

import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.AppointmentStatus;
import org.springframework.stereotype.Component;

@Component
public class ProfessionalConsultationCountCalculator {

    public int computeConsultationCount(ProfessionalProfile profile) {
        return (int) profile.getAppointments().stream()
                .filter(a -> !a.isArchived() && a.getStatus() == AppointmentStatus.COMPLETED)
                .count();
    }
}

package com.saudefacil.core.security;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
public class OwnershipValidator {

    public void verifyAppointmentAccess(Appointment appointment, String userId) {
        if (!isParticipant(appointment, userId)) {
            throw new AccessDeniedException("Access denied to appointment " + appointment.getId());
        }
    }

    /** Full address: participants only, in-person and not canceled. */
    public boolean canViewProfessionalAddress(Appointment appointment, String userId) {
        return appointment.getModality() == AppointmentModality.IN_PERSON
                && appointment.getStatus() != AppointmentStatus.CANCELED
                && isParticipant(appointment, userId);
    }

    public void verifyPatientOwnership(Appointment appointment, String userId) {
        if (!appointment.getPatient().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied: only the patient of this appointment can perform this action");
        }
    }

    public void verifyProfessionalOwnership(Appointment appointment, String userId) {
        if (!appointment.getProfessional().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Access denied: only the professional of this appointment can perform this action");
        }
    }

    private boolean isParticipant(Appointment appointment, String userId) {
        return appointment.getPatient().getUser().getId().equals(userId)
                || appointment.getProfessional().getUser().getId().equals(userId);
    }
}

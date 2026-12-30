package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.application.port.in.command.ScheduleAppointmentCommand;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.ProfessionalService;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.PaymentMethod;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AppointmentBookingService {
    private final AppointmentRepositoryPort appointmentRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final ProfessionalServiceRepositoryPort professionalServiceRepository;
    private final AppointmentNotificationPort appointmentNotification;
    private final AppointmentAvailabilityValidator availabilityValidator;
    private final BusinessMetrics businessMetrics;
    private final AppointmentMapper mapper;
    private final ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;

    /**
     * Lock order: the patient row first, then the professional's agenda (inside validate). Every
     * booking takes them in this order, so two bookings for one patient serialise and cannot deadlock.
     */
    @Transactional
    public AppointmentBooking book(ScheduleAppointmentCommand command) {
        PatientProfile patient = findPatientForUpdate(command.userId());
        ProfessionalProfile professional = findProfessional(command.professionalId());
        ProfessionalService service = resolveService(command);
        PaymentMethod chosenMethod = validatePaymentMethod(professional, command.chosenPaymentMethod());
        int duration = availabilityValidator.validate(new BookingSlot(command.professionalId(),
                command.scheduledAt(), service != null ? service.getDurationMinutes() : null, null));
        BigDecimal paymentAmount = service != null ? service.getPrice() : professional.getConsultationPrice();
        Appointment appointment = Appointment.schedule(
                patient, professional, command.scheduledAt(), command.reason(), command.notes(),
                command.modality() != null ? command.modality() : AppointmentModality.IN_PERSON,
                service, paymentAmount, chosenMethod);
        availabilityValidator.assertPatientFree(patient.getId(), command.scheduledAt(), duration, null);
        appointment.setDurationMinutes(duration);
        appointmentLimitGuard.ensureCanCreate(professional, command.scheduledAt());
        Appointment saved = appointmentRepository.save(appointment);
        appointmentNotification.notifyScheduled(saved);
        businessMetrics.recordAppointmentCreated();
        return new AppointmentBooking(saved, professional, mapper.toResponseDTO(saved));
    }

    private PatientProfile findPatientForUpdate(String userId) {
        return patientProfileRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient profile not found for user: " + userId));
    }

    private ProfessionalProfile findProfessional(String professionalId) {
        ProfessionalProfile professional = professionalProfileRepository.findById(professionalId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", professionalId));
        if (professional.getStatus() != ProfessionalProfileStatus.ACTIVE) {
            throw new BadRequestException("Professional is not accepting appointments");
        }
        return professional;
    }

    private ProfessionalService resolveService(ScheduleAppointmentCommand command) {
        if (command.serviceId() == null || command.serviceId().isBlank()) {
            return null;
        }
        ProfessionalService service = professionalServiceRepository.findById(command.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalService", command.serviceId()));
        if (service.getProfessional() == null
                || !command.professionalId().equals(service.getProfessional().getId())) {
            throw new BadRequestException("This service does not belong to the chosen professional");
        }
        if (!service.isActive()) {
            throw new BadRequestException("This service is no longer available");
        }
        if (service.isRequiresConsultation()) {
            throw new BadRequestException(
                    "This service requires a prior consultation and cannot be scheduled directly.");
        }
        return service;
    }

    private PaymentMethod validatePaymentMethod(ProfessionalProfile professional, PaymentMethod chosenMethod) {
        if (chosenMethod != null && !professional.getAcceptedPaymentMethods().isEmpty()
                && !professional.getAcceptedPaymentMethods().contains(chosenMethod)) {
            throw new BadRequestException("Payment method not accepted by this professional: " + chosenMethod);
        }
        return chosenMethod;
    }
}

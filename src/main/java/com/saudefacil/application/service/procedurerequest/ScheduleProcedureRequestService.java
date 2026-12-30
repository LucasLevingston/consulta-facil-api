package com.saudefacil.application.service.procedurerequest;

import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.api.dto.procedurerequest.ProcedureRequestResponseDTO;
import com.saudefacil.api.dto.procedurerequest.ScheduleProcedureRequestDTO;
import com.saudefacil.application.service.appointment.AppointmentAvailabilityValidator;
import com.saudefacil.application.service.appointment.BookingSlot;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProcedureRequest;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.ProcedureRequestStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.application.port.in.procedurerequest.ScheduleProcedureRequestUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ScheduleProcedureRequestService implements ScheduleProcedureRequestUseCase {

    private final ProcedureRequestRepositoryPort procedureRequestRepository;
    private final AppointmentRepositoryPort appointmentRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final BusinessMetrics businessMetrics;
    private final AppointmentAvailabilityValidator availabilityValidator;

    @Transactional
    public ProcedureRequestResponseDTO execute(String requestId, String patientUserId, ScheduleProcedureRequestDTO dto) {
        ProcedureRequest request = procedureRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("ProcedureRequest", requestId));

        PatientProfile patient = patientProfileRepository.findByUserIdForUpdate(patientUserId)
                .orElseThrow(() -> new ResourceNotFoundException("PatientProfile not found for user: " + patientUserId));

        // Patient row is locked above, before the professional's agenda is validated (same order as AppointmentBookingService).
        if (!request.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("This procedure request does not belong to you");
        }

        if (request.getStatus() != ProcedureRequestStatus.PENDING) {
            throw new BadRequestException("Only pending procedure requests can be scheduled");
        }

        if (request.getProfessional().getStatus() != ProfessionalProfileStatus.ACTIVE) {
            throw new BadRequestException("Professional is not accepting appointments");
        }

        int duration = availabilityValidator.validate(new BookingSlot(request.getProfessional().getId(),
                dto.getScheduledAt(), request.getService().getDurationMinutes(), null));
        availabilityValidator.assertPatientFree(request.getPatient().getId(), dto.getScheduledAt(), duration, null);

        Appointment appointment = Appointment.builder()
                .patient(request.getPatient())
                .professional(request.getProfessional())
                .scheduledAt(dto.getScheduledAt())
                .durationMinutes(duration)
                .reason(request.getService().getName())
                .modality(dto.getModality() != null ? dto.getModality() : AppointmentModality.IN_PERSON)
                .status(AppointmentStatus.PENDING)
                .service(request.getService())
                .paymentAmount(request.getService().getPrice())
                .build();

        Appointment savedAppointment = appointmentRepository.save(appointment);

        request.setAppointment(savedAppointment);
        request.setStatus(ProcedureRequestStatus.SCHEDULED);
        ProcedureRequestResponseDTO response = CreateProcedureRequestService.toResponseDTO(procedureRequestRepository.save(request));
        businessMetrics.recordProcedureRequestScheduled();
        return response;
    }
}

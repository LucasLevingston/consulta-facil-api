package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.RateAppointmentUseCase;
import com.saudefacil.application.port.in.command.RateAppointmentCommand;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RateAppointmentService implements RateAppointmentUseCase {
    private final AppointmentRepositoryPort appointmentRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final AppointmentMapper mapper;

    @Override
    @Transactional
    public AppointmentResponseDTO execute(RateAppointmentCommand command) {
        Appointment appointment = appointmentRepository.findById(command.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", command.appointmentId()));

        PatientProfile patient = patientProfileRepository.findByUserId(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient profile not found for user: " + command.userId()));

        if (!appointment.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("You can only rate your own appointments");
        }

        appointment.rate(command.stars(), command.comment());
        return mapper.toResponseDTO(appointmentRepository.save(appointment));
    }
}

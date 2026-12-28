package com.consultafacil.application.service.appointment;

import java.time.LocalDateTime;
import java.time.Clock;
import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.application.port.in.appointment.CheckInByStaffUseCase;
import com.consultafacil.application.port.in.appointment.ListAwaitingCheckInUseCase;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CheckInByStaffService implements CheckInByStaffUseCase {

    private final ListAwaitingCheckInUseCase listAwaitingCheckIn;
    private final AppointmentRepositoryPort appointmentRepository;
    private final Clock clock;

    @Override
    @Transactional
    public AppointmentResponseDTO execute(String appointmentId, String userId, String role) {
        AppointmentResponseDTO awaiting = listAwaitingCheckIn.execute(userId, role).stream()
                .filter(a -> a.getId().equals(appointmentId))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Appointment is not awaiting check-in today at your front desk"));

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        appointment.checkIn(LocalDateTime.now(clock));
        Appointment saved = appointmentRepository.save(appointment);

        awaiting.setStatus(saved.getStatus());
        awaiting.setCheckedInAt(saved.getCheckedInAt());
        return awaiting;
    }
}

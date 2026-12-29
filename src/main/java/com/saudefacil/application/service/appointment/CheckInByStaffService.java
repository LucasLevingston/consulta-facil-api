package com.saudefacil.application.service.appointment;

import java.time.LocalDateTime;
import java.time.Clock;
import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.CheckInByStaffUseCase;
import com.saudefacil.application.port.in.appointment.ListAwaitingCheckInUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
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

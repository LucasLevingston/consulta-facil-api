package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.GetAppointmentByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetAppointmentByIdService implements GetAppointmentByIdUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final OwnershipValidator ownershipValidator;
    private final AppointmentMapper mapper;
    private final AppointmentProfessionalAddressMapper addressMapper;

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponseDTO execute(String appointmentId, String authenticatedUserId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        ownershipValidator.verifyAppointmentAccess(appointment, authenticatedUserId);
        AppointmentResponseDTO response = mapper.toResponseDTO(appointment);
        if (ownershipValidator.canViewProfessionalAddress(appointment, authenticatedUserId)) {
            response.setProfessionalAddress(addressMapper.toDTO(appointment.getProfessional()));
        }
        return response;
    }
}

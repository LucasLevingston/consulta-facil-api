package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("WalkInAppointmentService: monthly limit is checked under the agenda lock")
class WalkInAppointmentServiceLockTest extends WalkInAppointmentServiceTestBase {

    @Test
    @DisplayName("Locks the professional's agenda before the monthly limit is checked")
    void create_locksAgendaBeforeCheckingMonthlyLimit() {
        when(userRepository.findById("pro-1")).thenReturn(Optional.of(professionalUser));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(professionalProfileRepository.findByUserId("pro-1")).thenReturn(Optional.of(professional));
        when(patientProfileRepository.findById("patprof-1")).thenReturn(Optional.of(patient));

        CreateWalkInAppointmentDTO dto = buildDTO("patprof-1", null, "529.982.247-25");
        service.create("pro-1", dto);

        InOrder order = inOrder(appointmentRepository, appointmentLimitGuard);
        order.verify(appointmentRepository).lockProfessionalAgenda("prof-1");
        order.verify(appointmentLimitGuard).ensureCanCreate(any(), any());
    }
}

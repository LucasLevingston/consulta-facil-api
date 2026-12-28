package com.consultafacil.application.service.clinic;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicReceptionist;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RemoveReceptionistServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    @Mock
    UserRepositoryPort userRepository;

    RemoveReceptionistService service;
    User owner;
    User receptionist;
    Clinic clinic;
    ClinicReceptionist clinicReceptionist;

    @BeforeEach
    void setUp() {
        service = new RemoveReceptionistService(
                clinicRepository,
                clinicReceptionistRepository,
                userRepository
        );

        owner = User.builder()
                .id("owner-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        receptionist = User.builder()
                .id("receptionist-1")
                .name("Maria Santos")
                .email("maria@example.com")
                .role(UserRole.RECEPTIONIST)
                .build();

        clinic = Clinic.builder()
                .id("clinic-1")
                .name("Clinic Silva")
                .description("A great clinic")
                .phone("11999999999")
                .address("Rua A, 123")
                .city("São Paulo")
                .state("SP")
                .zipCode("01310100")
                .latitude(-23.5505)
                .longitude(-46.6333)
                .imageUrl("http://example.com/clinic.jpg")
                .owner(owner)
                .status("ACTIVE")
                .build();

        clinicReceptionist = ClinicReceptionist.builder()
                .id("clinic-receptionist-1")
                .clinic(clinic)
                .user(receptionist)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void execute_validRemoveRequest_removesReceptionistSuccessfully() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findById("clinic-receptionist-1")).thenReturn(Optional.of(clinicReceptionist));
        when(clinicReceptionistRepository.existsByUserId("receptionist-1")).thenReturn(false);

        service.execute("clinic-1", "clinic-receptionist-1", "owner-1");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findById("clinic-receptionist-1");
        verify(clinicReceptionistRepository).delete(clinicReceptionist);
        verify(clinicReceptionistRepository).existsByUserId("receptionist-1");
        verify(userRepository).save(receptionist);
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "clinic-receptionist-1", "owner-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findById("unknown-clinic");
        verify(clinicReceptionistRepository, never()).findById(any());
        verify(clinicReceptionistRepository, never()).delete(any());
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "clinic-receptionist-1", "other-user"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only clinic owner can remove receptionists");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository, never()).findById(any());
        verify(clinicReceptionistRepository, never()).delete(any());
    }

    @Test
    void execute_receptionistNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findById("unknown-receptionist")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "unknown-receptionist", "owner-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ClinicReceptionist");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findById("unknown-receptionist");
        verify(clinicReceptionistRepository, never()).delete(any());
    }

    @Test
    void execute_receptionistDoesNotBelongToClinic_throwsBadRequestException() {
        Clinic otherClinic = Clinic.builder()
                .id("clinic-2")
                .name("Other Clinic")
                .owner(owner)
                .status("ACTIVE")
                .build();

        ClinicReceptionist clinicReceptionistOtherClinic = ClinicReceptionist.builder()
                .id("clinic-receptionist-1")
                .clinic(otherClinic)
                .user(receptionist)
                .build();

        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findById("clinic-receptionist-1")).thenReturn(Optional.of(clinicReceptionistOtherClinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "clinic-receptionist-1", "owner-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to this clinic");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findById("clinic-receptionist-1");
        verify(clinicReceptionistRepository, never()).delete(any());
    }

    @Test
    void execute_userStillReceptionistInOtherClinic_doesNotChangeRole() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findById("clinic-receptionist-1")).thenReturn(Optional.of(clinicReceptionist));
        when(clinicReceptionistRepository.existsByUserId("receptionist-1")).thenReturn(true);

        service.execute("clinic-1", "clinic-receptionist-1", "owner-1");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findById("clinic-receptionist-1");
        verify(clinicReceptionistRepository).delete(clinicReceptionist);
        verify(clinicReceptionistRepository).existsByUserId("receptionist-1");
        verify(userRepository, never()).save(any());
    }

    @Test
    void execute_staleEntryOfProfessional_keepsProfessionalRole() {
        User professional = User.builder().id("prof-1").role(UserRole.PROFESSIONAL).build();
        ClinicReceptionist staleEntry = ClinicReceptionist.builder()
                .id("clinic-receptionist-2").clinic(clinic).user(professional).build();
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findById("clinic-receptionist-2")).thenReturn(Optional.of(staleEntry));

        service.execute("clinic-1", "clinic-receptionist-2", "owner-1");

        verify(clinicReceptionistRepository).delete(staleEntry);
        org.junit.jupiter.api.Assertions.assertEquals(UserRole.PROFESSIONAL, professional.getRole());
        verify(userRepository, never()).save(any());
    }
}

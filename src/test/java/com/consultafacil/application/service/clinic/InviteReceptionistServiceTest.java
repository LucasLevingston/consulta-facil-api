package com.consultafacil.application.service.clinic;

import com.consultafacil.api.dto.receptionist.InviteReceptionistDTO;
import com.consultafacil.api.dto.receptionist.ReceptionistResponseDTO;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InviteReceptionistServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    UserRepositoryPort userRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    InviteReceptionistService service;
    User owner;
    User receptionist;
    Clinic clinic;
    InviteReceptionistDTO inviteDto;

    @BeforeEach
    void setUp() {
        service = new InviteReceptionistService(
                clinicRepository,
                userRepository,
                clinicReceptionistRepository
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
                .role(UserRole.PATIENT)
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

        inviteDto = new InviteReceptionistDTO();
        inviteDto.setEmail("maria@example.com");
    }

    @Test
    void execute_validInviteRequest_invitesReceptionistSuccessfully() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("clinic-1", "receptionist-1")).thenReturn(false);

        ClinicReceptionist savedReceptionist = ClinicReceptionist.builder()
                .id("clinic-receptionist-1")
                .clinic(clinic)
                .user(receptionist)
                .createdAt(LocalDateTime.now())
                .build();

        when(clinicReceptionistRepository.save(any(ClinicReceptionist.class))).thenReturn(savedReceptionist);

        ReceptionistResponseDTO result = service.execute("clinic-1", "owner-1", inviteDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("clinic-receptionist-1");
        assertThat(result.getName()).isEqualTo("Maria Santos");
        assertThat(result.getEmail()).isEqualTo("maria@example.com");

        verify(clinicRepository).findById("clinic-1");
        verify(userRepository).findByEmail("maria@example.com");
        verify(clinicReceptionistRepository).existsByClinicIdAndUserId("clinic-1", "receptionist-1");
        verify(userRepository).save(receptionist);
        verify(clinicReceptionistRepository).save(any(ClinicReceptionist.class));
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "owner-1", inviteDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findById("unknown-clinic");
        verify(userRepository, never()).findByEmail(any());
        verify(clinicReceptionistRepository, never()).save(any());
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "other-user", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only clinic owner can invite receptionists");

        verify(clinicRepository).findById("clinic-1");
        verify(userRepository, never()).findByEmail(any());
        verify(clinicReceptionistRepository, never()).save(any());
    }

    @Test
    void execute_userNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User with email");

        verify(clinicRepository).findById("clinic-1");
        verify(userRepository).findByEmail("maria@example.com");
        verify(clinicReceptionistRepository, never()).save(any());
    }

    @Test
    void execute_userAlreadyReceptionist_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(receptionist));
        when(clinicReceptionistRepository.existsByClinicIdAndUserId("clinic-1", "receptionist-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "owner-1", inviteDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already a receptionist of this clinic");

        verify(clinicRepository).findById("clinic-1");
        verify(userRepository).findByEmail("maria@example.com");
        verify(clinicReceptionistRepository).existsByClinicIdAndUserId("clinic-1", "receptionist-1");
        verify(clinicReceptionistRepository, never()).save(any());
    }
}

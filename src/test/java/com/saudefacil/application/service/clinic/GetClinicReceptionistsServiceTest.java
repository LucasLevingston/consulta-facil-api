package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.receptionist.ReceptionistResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicReceptionist;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetClinicReceptionistsServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicReceptionistRepositoryPort clinicReceptionistRepository;

    GetClinicReceptionistsService service;
    User clinicOwner;
    User receptionist1;
    User receptionist2;
    Clinic clinic;
    ClinicReceptionist clinicReceptionist1;
    ClinicReceptionist clinicReceptionist2;

    @BeforeEach
    void setUp() {
        service = new GetClinicReceptionistsService(clinicRepository, clinicReceptionistRepository);

        clinicOwner = User.builder()
                .id("owner-1")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        receptionist1 = User.builder()
                .id("receptionist-1")
                .name("Maria Reception")
                .email("maria@example.com")
                .role(UserRole.RECEPTIONIST)
                .build();

        receptionist2 = User.builder()
                .id("receptionist-2")
                .name("João Reception")
                .email("joao@example.com")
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
                .owner(clinicOwner)
                .status("ACTIVE")
                .build();

        clinicReceptionist1 = ClinicReceptionist.builder()
                .id("clin-rec-1")
                .clinic(clinic)
                .user(receptionist1)
                .createdAt(LocalDateTime.now())
                .build();

        clinicReceptionist2 = ClinicReceptionist.builder()
                .id("clin-rec-2")
                .clinic(clinic)
                .user(receptionist2)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void execute_clinicOwnerRetrievesReceptionists_returnsReceptionistList() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findByClinicId("clinic-1"))
                .thenReturn(List.of(clinicReceptionist1, clinicReceptionist2));

        List<ReceptionistResponseDTO> result = service.execute("clinic-1", "owner-1");

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("clin-rec-1");
        assertThat(result.get(0).getName()).isEqualTo("Maria Reception");
        assertThat(result.get(0).getEmail()).isEqualTo("maria@example.com");
        assertThat(result.get(0).getUserId()).isEqualTo("receptionist-1");
        assertThat(result.get(1).getId()).isEqualTo("clin-rec-2");
        assertThat(result.get(1).getName()).isEqualTo("João Reception");
        assertThat(result.get(1).getEmail()).isEqualTo("joao@example.com");
        assertThat(result.get(1).getUserId()).isEqualTo("receptionist-2");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findByClinicId("clinic-1");
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "owner-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findById("unknown-clinic");
    }

    @Test
    void execute_nonOwnerRequestsReceptionists_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "other-user"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only clinic owner can view receptionists");

        verify(clinicRepository).findById("clinic-1");
    }

    @Test
    void execute_clinicWithNoReceptionists_returnsEmptyList() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findByClinicId("clinic-1")).thenReturn(Collections.emptyList());

        List<ReceptionistResponseDTO> result = service.execute("clinic-1", "owner-1");

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(clinicRepository).findById("clinic-1");
        verify(clinicReceptionistRepository).findByClinicId("clinic-1");
    }

    @Test
    void execute_softDeletedReceptionist_isNotListed() {
        User closed = User.builder()
                .id("receptionist-3").name("Ex Reception").email("ex@example.com")
                .role(UserRole.RECEPTIONIST).deletedAt(LocalDateTime.now()).build();
        ClinicReceptionist closedReceptionist = ClinicReceptionist.builder()
                .id("clin-rec-3").clinic(clinic).user(closed).createdAt(LocalDateTime.now()).build();
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicReceptionistRepository.findByClinicId("clinic-1"))
                .thenReturn(List.of(clinicReceptionist1, closedReceptionist));

        List<ReceptionistResponseDTO> result = service.execute("clinic-1", "owner-1");

        assertThat(result).extracting(ReceptionistResponseDTO::getId).containsExactly("clin-rec-1");
    }
}

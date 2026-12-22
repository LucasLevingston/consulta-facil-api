package com.consultafacil.application.service.clinic;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMemberId;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RemoveClinicMemberServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMemberRepositoryPort clinicMemberRepository;

    @Mock
    EntityManager entityManager;

    @InjectMocks
    RemoveClinicMemberService service;

    User owner;
    User otherUser;
    Clinic clinic;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "em", entityManager);

        owner = User.builder()
                .id("user-owner")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        otherUser = User.builder()
                .id("user-other")
                .name("Dr. Santos")
                .email("santos@example.com")
                .role(UserRole.PROFESSIONAL)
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
    }

    @Test
    void execute_validRemoveRequest_removesClinicMemberSuccessfully() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        service.execute("clinic-1", "prof-1", "user-owner");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicMemberRepository).deleteById(any(ClinicMemberId.class));
    }

    @Test
    void execute_clinicNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("unknown-clinic")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-clinic", "prof-1", "user-owner"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Clinic");

        verify(clinicRepository).findById("unknown-clinic");
    }

    @Test
    void execute_userNotClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-other"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only the clinic owner can remove members");

        verify(clinicRepository).findById("clinic-1");
    }

    @Test
    void execute_ownerRemovingOwnProfessional_removesSuccessfully() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        service.execute("clinic-1", "prof-2", "user-owner");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicMemberRepository).deleteById(any(ClinicMemberId.class));
    }
}

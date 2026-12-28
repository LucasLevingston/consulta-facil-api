package com.consultafacil.application.service.clinic;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.user.UserRepositoryPort;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddClinicMemberServiceTest {

    @Mock
    ClinicRepositoryPort clinicRepository;

    @Mock
    ClinicMemberRepositoryPort clinicMemberRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    EntityManager entityManager;

    @Mock
    UserRepositoryPort userRepository;

    @InjectMocks
    AddClinicMemberService service;

    User owner;
    User professional;
    Clinic clinic;
    ProfessionalProfile professionalProfile;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "em", entityManager);

        owner = User.builder()
                .id("user-owner")
                .name("Dr. Silva")
                .email("silva@example.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professional = User.builder()
                .id("user-prof")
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

        professionalProfile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(professional)
                .build();
    }

    @Test
    void execute_validInput_addsMemberToClinic() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);

        service.execute("clinic-1", "prof-1", "user-owner");

        verify(clinicRepository).findById("clinic-1");
        verify(professionalProfileRepository).findById("prof-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
        verify(clinicMemberRepository).save(org.mockito.ArgumentMatchers.any());
        verify(entityManager).flush();
        verify(entityManager).clear();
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
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("unknown-prof")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "unknown-prof", "user-owner"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Professional");

        verify(clinicRepository).findById("clinic-1");
        verify(professionalProfileRepository).findById("unknown-prof");
    }

    @Test
    void execute_notClinicOwner_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));

        when(userRepository.findById("user-not-owner")).thenReturn(Optional.of(
                User.builder().id("user-not-owner").role(UserRole.PROFESSIONAL).build()));

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-not-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only the clinic owner or an admin can add members");

        verify(clinicRepository).findById("clinic-1");
    }

    @Test
    void execute_adminAddsToAnyClinic_addsMember() {
        User admin = User.builder().id("user-admin").role(UserRole.ADMIN).build();
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(userRepository.findById("user-admin")).thenReturn(Optional.of(admin));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);

        service.execute("clinic-1", "prof-1", "user-admin");

        verify(clinicMemberRepository).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void execute_professionalAlreadyMember_throwsBadRequestException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(true);

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-1", "user-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Professional is already a member of this clinic");

        verify(clinicRepository).findById("clinic-1");
        verify(professionalProfileRepository).findById("prof-1");
        verify(clinicMemberRepository).existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1");
    }

    @Test
    void execute_validOwnerAddsMultipleMembers_addsSuccessfully() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professionalProfile));
        when(clinicMemberRepository.existsByClinicIdAndProfessionalProfileId("clinic-1", "prof-1")).thenReturn(false);

        service.execute("clinic-1", "prof-1", "user-owner");

        verify(clinicMemberRepository).save(org.mockito.ArgumentMatchers.any());
    }
}

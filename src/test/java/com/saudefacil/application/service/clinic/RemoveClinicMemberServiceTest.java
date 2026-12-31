package com.saudefacil.application.service.clinic;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicMember;
import com.saudefacil.domain.entity.ClinicMemberId;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.clinic.ClinicMemberRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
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
import static org.mockito.Mockito.never;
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
        when(clinicMemberRepository.findById(any(ClinicMemberId.class)))
                .thenReturn(Optional.of(member("prof-1", "user-prof-1")));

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
        when(clinicMemberRepository.findById(any(ClinicMemberId.class)))
                .thenReturn(Optional.of(member("prof-2", "user-prof-2")));

        service.execute("clinic-1", "prof-2", "user-owner");

        verify(clinicRepository).findById("clinic-1");
        verify(clinicMemberRepository).deleteById(any(ClinicMemberId.class));
    }

    @Test
    void execute_targetIsTheOwner_isForbiddenAndNothingIsDeleted() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicMemberRepository.findById(any(ClinicMemberId.class)))
                .thenReturn(Optional.of(member("prof-owner", "user-owner")));

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-owner", "user-owner"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("owner cannot be removed");

        verify(clinicMemberRepository, never()).deleteById(any(ClinicMemberId.class));
    }

    @Test
    void execute_professionalIsNotAMember_throwsResourceNotFoundException() {
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
        when(clinicMemberRepository.findById(any(ClinicMemberId.class))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("clinic-1", "prof-stranger", "user-owner"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ClinicMember");

        verify(clinicMemberRepository, never()).deleteById(any(ClinicMemberId.class));
    }

    private ClinicMember member(String professionalProfileId, String userId) {
        User user = User.builder().id(userId).name("Dr. Membro").email(userId + "@example.com")
                .role(UserRole.PROFESSIONAL).build();
        return ClinicMember.builder()
                .id(new ClinicMemberId("clinic-1", professionalProfileId))
                .professionalProfile(ProfessionalProfile.builder().id(professionalProfileId).user(user).build())
                .build();
    }
}

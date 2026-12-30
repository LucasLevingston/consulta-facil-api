package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchProfessionalsBySpecialtyServiceTest {

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalPublicResponseMapper mapper;

    SearchProfessionalsBySpecialtyService service;

    User professional1;
    User professional2;
    ProfessionalProfile profile1;
    ProfessionalProfile profile2;

    @BeforeEach
    void setUp() {
        service = new SearchProfessionalsBySpecialtyService(professionalProfileRepository, mapper);

        professional1 = User.builder()
                .id("prof-1")
                .name("Dr. Silva")
                .email("silva@e.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        professional2 = User.builder()
                .id("prof-2")
                .name("Dr. Santos")
                .email("santos@e.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        profile1 = ProfessionalProfile.builder()
                .id("profile-1")
                .user(professional1)
                .specialty(Specialty.CARDIOLOGIA)
                .profession(ProfessionalType.MEDICO)
                .status(ProfessionalProfileStatus.ACTIVE)
                .build();

        profile2 = ProfessionalProfile.builder()
                .id("profile-2")
                .user(professional2)
                .specialty(Specialty.CARDIOLOGIA)
                .profession(ProfessionalType.MEDICO)
                .status(ProfessionalProfileStatus.ACTIVE)
                .build();
    }

    @Test
    void execute_validSpecialty_returnsProfessionals() {
        Pageable pageable = PageRequest.of(0, 10);

        ProfessionalResponseDTO dto1 = ProfessionalResponseDTO.builder()
                .id("profile-1")
                .name("Dr. Silva")
                .specialty("CARDIOLOGIA")
                .build();

        ProfessionalResponseDTO dto2 = ProfessionalResponseDTO.builder()
                .id("profile-2")
                .name("Dr. Santos")
                .specialty("CARDIOLOGIA")
                .build();

        Page<ProfessionalProfile> page = new PageImpl<>(List.of(profile1, profile2), pageable, 2);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(page);

        when(mapper.toPublicResponseDTO(profile1)).thenReturn(dto1);
        when(mapper.toPublicResponseDTO(profile2)).thenReturn(dto2);

        Page<ProfessionalResponseDTO> result = service.execute("CARDIOLOGIA", pageable);

        assertThat(result).isNotEmpty();
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).hasSize(2);
    }

    @Test
    void execute_lowercaseSpecialty_returnsProfessionals() {
        Pageable pageable = PageRequest.of(0, 10);

        ProfessionalResponseDTO dto = ProfessionalResponseDTO.builder()
                .id("profile-1")
                .name("Dr. Silva")
                .specialty("CARDIOLOGIA")
                .build();

        Page<ProfessionalProfile> page = new PageImpl<>(List.of(profile1), pageable, 1);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(page);

        when(mapper.toPublicResponseDTO(profile1)).thenReturn(dto);

        Page<ProfessionalResponseDTO> result = service.execute("cardiologia", pageable);

        assertThat(result).isNotEmpty();
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void execute_mixedCaseSpecialty_returnsProfessionals() {
        Pageable pageable = PageRequest.of(0, 10);

        ProfessionalResponseDTO dto = ProfessionalResponseDTO.builder()
                .id("profile-1")
                .name("Dr. Silva")
                .specialty("CARDIOLOGIA")
                .build();

        Page<ProfessionalProfile> page = new PageImpl<>(List.of(profile1), pageable, 1);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(page);

        when(mapper.toPublicResponseDTO(profile1)).thenReturn(dto);

        Page<ProfessionalResponseDTO> result = service.execute("CaRdIoLoGiA", pageable);

        assertThat(result).isNotEmpty();
    }

    @Test
    void execute_invalidSpecialty_returnsEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10);

        Page<ProfessionalResponseDTO> result = service.execute("INVALID_SPECIALTY", pageable);

        assertThat(result).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    void execute_emptyResults_returnsEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ProfessionalProfile> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(emptyPage);

        Page<ProfessionalResponseDTO> result = service.execute("CARDIOLOGIA", pageable);

        assertThat(result).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    void execute_pagination_appliesCorrectly() {
        Pageable pageable = PageRequest.of(1, 5);

        ProfessionalResponseDTO dto = ProfessionalResponseDTO.builder()
                .id("profile-1")
                .name("Dr. Silva")
                .specialty("CARDIOLOGIA")
                .build();

        Page<ProfessionalProfile> page = new PageImpl<>(List.of(profile1), pageable, 15);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(page);

        when(mapper.toPublicResponseDTO(profile1)).thenReturn(dto);

        Page<ProfessionalResponseDTO> result = service.execute("CARDIOLOGIA", pageable);

        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(15);
    }

    @Test
    void execute_singleProfessional_returnsSingleResult() {
        Pageable pageable = PageRequest.of(0, 10);

        ProfessionalResponseDTO dto = ProfessionalResponseDTO.builder()
                .id("profile-1")
                .name("Dr. Silva")
                .specialty("CARDIOLOGIA")
                .build();

        Page<ProfessionalProfile> page = new PageImpl<>(List.of(profile1), pageable, 1);

        when(professionalProfileRepository.findBySpecialtyAndStatus(
                eq(Specialty.CARDIOLOGIA),
                eq(ProfessionalProfileStatus.ACTIVE),
                eq(pageable)
        )).thenReturn(page);

        when(mapper.toPublicResponseDTO(profile1)).thenReturn(dto);

        Page<ProfessionalResponseDTO> result = service.execute("CARDIOLOGIA", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Dr. Silva");
    }
}

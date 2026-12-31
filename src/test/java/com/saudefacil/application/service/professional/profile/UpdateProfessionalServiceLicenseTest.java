package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.CreateProfessionalDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.core.exception.DuplicateResourceException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateProfessionalServiceLicenseTest {

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalProfileMapper professionalProfileMapper;

    @InjectMocks
    UpdateProfessionalService service;

    private ProfessionalProfile professionalProfile;
    private CreateProfessionalDTO validDto;

    @BeforeEach
    void setUp() {
        professionalProfile = ProfessionalProfile.builder()
                .id("prof-1")
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM1234567")
                .build();

        validDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM1234567")
                .build();
    }

    @Test
    void execute_duplicateLicenseNumber_throwsDuplicateResourceException() {
        CreateProfessionalDTO updateDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("DUPLICATE1234567")
                .build();

        when(professionalProfileRepository.findById("prof-1"))
                .thenReturn(Optional.of(professionalProfile));
        when(professionalProfileRepository.existsByLicenseNumber("DUPLICATE1234567"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.execute("prof-1", updateDto))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Professional")
                .hasMessageContaining("license number")
                .hasMessageContaining("DUPLICATE1234567");

        verify(professionalProfileRepository, never()).save(any(ProfessionalProfile.class));
    }

    @Test
    void execute_sameLicenseNumber_allowsUpdate() {
        CreateProfessionalDTO updateDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.NEUROLOGIA)
                .licenseNumber("CRM1234567")
                .build();

        when(professionalProfileRepository.findById("prof-1"))
                .thenReturn(Optional.of(professionalProfile));
        when(professionalProfileRepository.save(any(ProfessionalProfile.class)))
                .thenReturn(professionalProfile);

        ProfessionalResponseDTO expectedResponse = ProfessionalResponseDTO.builder()
                .id("prof-1")
                .build();

        when(professionalProfileMapper.toResponseDTO(any(ProfessionalProfile.class)))
                .thenReturn(expectedResponse);

        ProfessionalResponseDTO result = service.execute("prof-1", updateDto);

        assertThat(result).isNotNull();

        verify(professionalProfileRepository, never()).existsByLicenseNumber(any());
        verify(professionalProfileRepository).save(any(ProfessionalProfile.class));
    }

    @Test
    void execute_updatesLicenseNumber() {
        CreateProfessionalDTO updateDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM9999999")
                .build();

        when(professionalProfileRepository.findById("prof-1"))
                .thenReturn(Optional.of(professionalProfile));
        when(professionalProfileRepository.existsByLicenseNumber("CRM9999999"))
                .thenReturn(false);
        when(professionalProfileRepository.save(any(ProfessionalProfile.class)))
                .thenReturn(professionalProfile);

        when(professionalProfileMapper.toResponseDTO(any(ProfessionalProfile.class)))
                .thenReturn(ProfessionalResponseDTO.builder().id("prof-1").build());

        service.execute("prof-1", updateDto);

        ArgumentCaptor<ProfessionalProfile> captor = ArgumentCaptor.forClass(ProfessionalProfile.class);
        verify(professionalProfileRepository).save(captor.capture());

        ProfessionalProfile saved = captor.getValue();
        assertThat(saved.getLicenseNumber()).isEqualTo("CRM9999999");
    }

    @Test
    void execute_licenseNumberCheckSkippedWhenSame() {
        CreateProfessionalDTO updateDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM1234567")
                .build();

        when(professionalProfileRepository.findById("prof-1"))
                .thenReturn(Optional.of(professionalProfile));
        when(professionalProfileRepository.save(any(ProfessionalProfile.class)))
                .thenReturn(professionalProfile);

        when(professionalProfileMapper.toResponseDTO(any(ProfessionalProfile.class)))
                .thenReturn(ProfessionalResponseDTO.builder().id("prof-1").build());

        service.execute("prof-1", updateDto);

        verify(professionalProfileRepository, never()).existsByLicenseNumber("CRM1234567");
        verify(professionalProfileRepository).save(any(ProfessionalProfile.class));
    }

    @Test
    void execute_licenseNumberCheckPerformedWhenDifferent() {
        CreateProfessionalDTO updateDto = CreateProfessionalDTO.builder()
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM5555555")
                .build();

        when(professionalProfileRepository.findById("prof-1"))
                .thenReturn(Optional.of(professionalProfile));
        when(professionalProfileRepository.existsByLicenseNumber("CRM5555555"))
                .thenReturn(false);
        when(professionalProfileRepository.save(any(ProfessionalProfile.class)))
                .thenReturn(professionalProfile);

        when(professionalProfileMapper.toResponseDTO(any(ProfessionalProfile.class)))
                .thenReturn(ProfessionalResponseDTO.builder().id("prof-1").build());

        service.execute("prof-1", updateDto);

        verify(professionalProfileRepository).existsByLicenseNumber("CRM5555555");
        verify(professionalProfileRepository).save(any(ProfessionalProfile.class));
    }
}

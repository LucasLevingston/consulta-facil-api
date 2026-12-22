package com.consultafacil.application.service.professional.service;

import com.consultafacil.api.dto.professionalservice.CreateProfessionalServiceDTO;
import com.consultafacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.ProfessionalService;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.consultafacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateProfessionalServiceServiceTest {

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalServiceRepositoryPort professionalServiceRepository;

    CreateProfessionalServiceService service;
    User professional;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        service = new CreateProfessionalServiceService(professionalServiceRepository, professionalProfileRepository);

        professional = User.builder()
                .id("prof-1")
                .name("Dr. Silva")
                .email("silva@e.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        profile = ProfessionalProfile.builder()
                .id("profile-1")
                .user(professional)
                .build();
    }

    @Test
    void execute_validInput_createsServiceSuccessfully() {
        CreateProfessionalServiceDTO dto = CreateProfessionalServiceDTO.builder()
                .name("Consulta Cardiologia")
                .description("Consulta especializada em cardiologia")
                .price(new BigDecimal("150.00"))
                .durationMinutes(30)
                .requiresConsultation(false)
                .build();

        ProfessionalService savedService = ProfessionalService.builder()
                .id("svc-1")
                .professional(profile)
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .durationMinutes(dto.getDurationMinutes())
                .requiresConsultation(dto.isRequiresConsultation())
                .active(true)
                .build();

        when(professionalProfileRepository.findByUserId("prof-1")).thenReturn(Optional.of(profile));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(savedService);

        ProfessionalServiceResponseDTO result = service.execute("prof-1", dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("svc-1");
        assertThat(result.getName()).isEqualTo("Consulta Cardiologia");
        assertThat(result.getPrice()).isEqualByComparingTo("150.00");
        assertThat(result.getDurationMinutes()).isEqualTo(30);
        assertThat(result.isRequiresConsultation()).isFalse();
        assertThat(result.isActive()).isTrue();

        verify(professionalProfileRepository).findByUserId("prof-1");
        verify(professionalServiceRepository).save(any(ProfessionalService.class));
    }

    @Test
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        CreateProfessionalServiceDTO dto = CreateProfessionalServiceDTO.builder()
                .name("Service")
                .description("Description")
                .price(new BigDecimal("100.00"))
                .build();

        when(professionalProfileRepository.findByUserId("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown", dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile not found");
    }

    @Test
    void execute_allFieldsSet_mapsCorrectly() {
        CreateProfessionalServiceDTO dto = CreateProfessionalServiceDTO.builder()
                .name("Avaliação Inicial")
                .description("Primeira consulta completa")
                .price(new BigDecimal("200.00"))
                .durationMinutes(60)
                .requiresConsultation(true)
                .build();

        ProfessionalService savedService = ProfessionalService.builder()
                .id("svc-2")
                .professional(profile)
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .durationMinutes(dto.getDurationMinutes())
                .requiresConsultation(dto.isRequiresConsultation())
                .active(true)
                .build();

        when(professionalProfileRepository.findByUserId("prof-1")).thenReturn(Optional.of(profile));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(savedService);

        ProfessionalServiceResponseDTO result = service.execute("prof-1", dto);

        assertThat(result.getDurationMinutes()).isEqualTo(60);
        assertThat(result.isRequiresConsultation()).isTrue();
    }
}

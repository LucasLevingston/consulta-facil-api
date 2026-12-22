package com.consultafacil.application.service.professional.service;

import com.consultafacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
import com.consultafacil.api.dto.professionalservice.UpdateProfessionalServiceDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.ProfessionalService;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.UserRole;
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
class UpdateProfessionalServiceServiceTest {

    @Mock
    ProfessionalServiceRepositoryPort professionalServiceRepository;

    UpdateProfessionalServiceService service;
    User professional;
    ProfessionalProfile profile;
    ProfessionalService existingService;

    @BeforeEach
    void setUp() {
        service = new UpdateProfessionalServiceService(professionalServiceRepository);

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

        existingService = ProfessionalService.builder()
                .id("svc-1")
                .professional(profile)
                .name("Original Name")
                .description("Original Description")
                .price(new BigDecimal("100.00"))
                .durationMinutes(30)
                .requiresConsultation(false)
                .active(true)
                .build();
    }

    @Test
    void execute_updateName_successful() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .name("Updated Name")
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        ProfessionalServiceResponseDTO result = service.execute("svc-1", "prof-1", dto);

        assertThat(result.getName()).isEqualTo("Updated Name");
        verify(professionalServiceRepository).save(any(ProfessionalService.class));
    }

    @Test
    void execute_updatePrice_successful() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .price(new BigDecimal("200.00"))
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        service.execute("svc-1", "prof-1", dto);

        assertThat(existingService.getPrice()).isEqualByComparingTo("200.00");
    }

    @Test
    void execute_updateDuration_successful() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .durationMinutes(60)
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        service.execute("svc-1", "prof-1", dto);

        assertThat(existingService.getDurationMinutes()).isEqualTo(60);
    }

    @Test
    void execute_updateDescription_successful() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .description("New Description")
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        service.execute("svc-1", "prof-1", dto);

        assertThat(existingService.getDescription()).isEqualTo("New Description");
    }

    @Test
    void execute_updateRequiresConsultation_successful() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .requiresConsultation(true)
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        service.execute("svc-1", "prof-1", dto);

        assertThat(existingService.isRequiresConsultation()).isTrue();
    }

    @Test
    void execute_serviceNotFound_throwsResourceNotFoundException() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .name("New Name")
                .build();

        when(professionalServiceRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown", "prof-1", dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_userDoesNotOwn_throwsBadRequestException() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .name("New Name")
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));

        assertThatThrownBy(() -> service.execute("svc-1", "different-prof", dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not own");
    }

    @Test
    void execute_multipleUpdates_allFieldsUpdated() {
        UpdateProfessionalServiceDTO dto = UpdateProfessionalServiceDTO.builder()
                .name("New Service")
                .description("New Desc")
                .price(new BigDecimal("250.00"))
                .durationMinutes(45)
                .requiresConsultation(true)
                .build();

        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(existingService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(existingService);

        service.execute("svc-1", "prof-1", dto);

        assertThat(existingService.getName()).isEqualTo("New Service");
        assertThat(existingService.getDescription()).isEqualTo("New Desc");
        assertThat(existingService.getPrice()).isEqualByComparingTo("250.00");
        assertThat(existingService.getDurationMinutes()).isEqualTo(45);
        assertThat(existingService.isRequiresConsultation()).isTrue();
    }
}

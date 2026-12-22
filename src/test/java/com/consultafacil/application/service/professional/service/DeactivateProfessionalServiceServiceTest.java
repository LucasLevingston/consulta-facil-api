package com.consultafacil.application.service.professional.service;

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
class DeactivateProfessionalServiceServiceTest {

    @Mock
    ProfessionalServiceRepositoryPort professionalServiceRepository;

    DeactivateProfessionalServiceService service;
    User professional;
    ProfessionalProfile profile;
    ProfessionalService activeService;

    @BeforeEach
    void setUp() {
        service = new DeactivateProfessionalServiceService(professionalServiceRepository);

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

        activeService = ProfessionalService.builder()
                .id("svc-1")
                .professional(profile)
                .name("Service Name")
                .description("Service Description")
                .price(new BigDecimal("100.00"))
                .durationMinutes(30)
                .requiresConsultation(false)
                .active(true)
                .build();
    }

    @Test
    void execute_validOwner_deactivatesService() {
        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(activeService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(activeService);

        service.execute("svc-1", "prof-1");

        assertThat(activeService.isActive()).isFalse();
        verify(professionalServiceRepository).save(activeService);
    }

    @Test
    void execute_serviceNotFound_throwsResourceNotFoundException() {
        when(professionalServiceRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown", "prof-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_userDoesNotOwn_throwsBadRequestException() {
        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(activeService));

        assertThatThrownBy(() -> service.execute("svc-1", "different-prof"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not own");
    }

    @Test
    void execute_alreadyInactive_stillDeactivates() {
        activeService.setActive(false);
        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(activeService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(activeService);

        service.execute("svc-1", "prof-1");

        assertThat(activeService.isActive()).isFalse();
        verify(professionalServiceRepository).save(activeService);
    }

    @Test
    void execute_validatesSave() {
        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(activeService));
        when(professionalServiceRepository.save(any(ProfessionalService.class))).thenReturn(activeService);

        service.execute("svc-1", "prof-1");

        verify(professionalServiceRepository).findById("svc-1");
        verify(professionalServiceRepository).save(activeService);
    }
}

package com.consultafacil.application.service.professional.service;

import com.consultafacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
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
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProfessionalServicesServiceTest {

    @Mock
    ProfessionalServiceRepositoryPort professionalServiceRepository;

    GetProfessionalServicesService service;
    User professional;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        service = new GetProfessionalServicesService(professionalServiceRepository);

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
    void execute_returnsActiveServices() {
        ProfessionalService service1 = ProfessionalService.builder()
                .id("svc-1")
                .professional(profile)
                .name("Service 1")
                .description("Description 1")
                .price(new BigDecimal("100.00"))
                .durationMinutes(30)
                .requiresConsultation(false)
                .active(true)
                .build();

        ProfessionalService service2 = ProfessionalService.builder()
                .id("svc-2")
                .professional(profile)
                .name("Service 2")
                .description("Description 2")
                .price(new BigDecimal("150.00"))
                .durationMinutes(45)
                .requiresConsultation(true)
                .active(true)
                .build();

        when(professionalServiceRepository.findByProfessionalIdAndActiveTrue("profile-1"))
                .thenReturn(List.of(service1, service2));

        List<ProfessionalServiceResponseDTO> results = this.service.execute("profile-1");

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getName()).isEqualTo("Service 1");
        assertThat(results.get(1).getName()).isEqualTo("Service 2");

        verify(professionalServiceRepository).findByProfessionalIdAndActiveTrue("profile-1");
    }

    @Test
    void execute_emptyList_whenNoServices() {
        when(professionalServiceRepository.findByProfessionalIdAndActiveTrue("profile-1"))
                .thenReturn(Collections.emptyList());

        List<ProfessionalServiceResponseDTO> results = this.service.execute("profile-1");

        assertThat(results).isEmpty();
    }

    @Test
    void execute_mapsAllFieldsCorrectly() {
        ProfessionalService service1 = ProfessionalService.builder()
                .id("svc-100")
                .professional(profile)
                .name("Consulta Premium")
                .description("Consulta especializada")
                .price(new BigDecimal("350.50"))
                .durationMinutes(90)
                .requiresConsultation(true)
                .active(true)
                .build();

        when(professionalServiceRepository.findByProfessionalIdAndActiveTrue("profile-1"))
                .thenReturn(List.of(service1));

        List<ProfessionalServiceResponseDTO> results = this.service.execute("profile-1");

        assertThat(results).hasSize(1);
        ProfessionalServiceResponseDTO dto = results.get(0);
        assertThat(dto.getId()).isEqualTo("svc-100");
        assertThat(dto.getName()).isEqualTo("Consulta Premium");
        assertThat(dto.getDescription()).isEqualTo("Consulta especializada");
        assertThat(dto.getPrice()).isEqualByComparingTo("350.50");
        assertThat(dto.getDurationMinutes()).isEqualTo(90);
        assertThat(dto.isRequiresConsultation()).isTrue();
        assertThat(dto.isActive()).isTrue();
        assertThat(dto.getProfessionalId()).isEqualTo("profile-1");
        assertThat(dto.getProfessionalName()).isEqualTo("Dr. Silva");
    }

    @Test
    void execute_returnsMultipleServicesInOrder() {
        List<ProfessionalService> services = List.of(
                ProfessionalService.builder()
                        .id("s1").professional(profile).name("A").price(new BigDecimal("100")).active(true).build(),
                ProfessionalService.builder()
                        .id("s2").professional(profile).name("B").price(new BigDecimal("200")).active(true).build(),
                ProfessionalService.builder()
                        .id("s3").professional(profile).name("C").price(new BigDecimal("300")).active(true).build()
        );

        when(professionalServiceRepository.findByProfessionalIdAndActiveTrue("profile-1"))
                .thenReturn(services);

        List<ProfessionalServiceResponseDTO> results = this.service.execute("profile-1");

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getName()).isEqualTo("A");
        assertThat(results.get(1).getName()).isEqualTo("B");
        assertThat(results.get(2).getName()).isEqualTo("C");
    }
}

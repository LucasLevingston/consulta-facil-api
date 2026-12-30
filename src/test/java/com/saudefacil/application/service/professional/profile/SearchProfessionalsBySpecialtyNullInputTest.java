package com.saudefacil.application.service.professional.profile;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SearchProfessionalsBySpecialtyNullInputTest {

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Mock
    ProfessionalPublicResponseMapper mapper;

    SearchProfessionalsBySpecialtyService service;
    Pageable pageable;

    @BeforeEach
    void setUp() {
        service = new SearchProfessionalsBySpecialtyService(professionalProfileRepository, mapper);
        pageable = PageRequest.of(0, 10);
    }

    @Test
    void execute_nullSpecialty_returns400InsteadOfNullPointer() {
        assertThatThrownBy(() -> service.execute(null, pageable))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("specialty");

        verify(professionalProfileRepository, never()).findBySpecialtyAndStatus(any(), any(), any());
    }

    @Test
    void execute_unknownSpecialty_returnsEmptyPageWithoutQuerying() {
        Page<?> page = service.execute("NAO_EXISTE", pageable);

        assertThat(page.getContent()).isEmpty();
        verify(professionalProfileRepository, never()).findBySpecialtyAndStatus(any(), any(), any());
    }

    @Test
    void execute_blankSpecialty_keepsEmptyPageContract() {
        Page<?> page = service.execute("   ", pageable);

        assertThat(page.getContent()).isEmpty();
        verify(professionalProfileRepository, never()).findBySpecialtyAndStatus(any(), any(), any());
    }
}

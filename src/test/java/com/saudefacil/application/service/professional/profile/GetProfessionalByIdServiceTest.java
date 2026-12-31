package com.saudefacil.application.service.professional.profile;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.ProfessionalType;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetProfessionalByIdServiceTest {

    @Mock ProfessionalProfileWithCollectionsFinder finder;

    GetProfessionalByIdService service;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("u-1").name("Dra. Ana").email("ana@e.com")
                .password("x").role(UserRole.PROFESSIONAL).build();

        profile = ProfessionalProfile.builder()
                .id("prof-1")
                .user(user)
                .profession(ProfessionalType.MEDICO)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-12345")
                .status(ProfessionalProfileStatus.ACTIVE)
                .build();

        ProfessionalRatingCalculator ratingCalculator = new ProfessionalRatingCalculator();
        ProfessionalConsultationCountCalculator consultationCountCalculator = new ProfessionalConsultationCountCalculator();
        service = new GetProfessionalByIdService(finder,
                new ProfessionalPublicResponseMapper(
                        new ProfessionalProfileMapper(ratingCalculator, consultationCountCalculator)));
    }

    @Test
    void execute_found_returnsDTO() {
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        var result = service.execute("prof-1");

        assertThat(result.getId()).isEqualTo("prof-1");
        assertThat(result.getName()).isEqualTo("Dra. Ana");
    }

    @Test
    void execute_found_omitsPersonalContact() {
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        var result = service.execute("prof-1");

        assertThat(result.getEmail()).isNull();
        assertThat(result.getPhone()).isNull();
    }

    @Test
    void execute_hiddenProfile_throwsNotFound() {
        profile.withdrawFromSearch();
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        assertThatThrownBy(() -> service.execute("prof-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_notFound_throwsNotFound() {
        when(finder.findWithAllCollections("bad"))
                .thenThrow(new ResourceNotFoundException("Professional", "bad"));

        assertThatThrownBy(() -> service.execute("bad"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_closedAccount_throwsNotFound() {
        profile.getUser().setDeletedAt(java.time.LocalDateTime.now());
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        assertThatThrownBy(() -> service.execute("prof-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_pendingReview_throwsNotFound() {
        profile.setStatus(ProfessionalProfileStatus.PENDING_REVIEW);
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        assertThatThrownBy(() -> service.execute("prof-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void execute_rejected_throwsNotFound() {
        profile.setStatus(ProfessionalProfileStatus.REJECTED);
        when(finder.findWithAllCollections("prof-1")).thenReturn(profile);

        assertThatThrownBy(() -> service.execute("prof-1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

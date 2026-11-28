package com.consultafacil.application.service.professional.profile;

import com.consultafacil.api.dto.professional.ProfessionalResponseDTO;
import com.consultafacil.domain.entity.ProfessionalCertificate;
import com.consultafacil.domain.entity.ProfessionalEducation;
import com.consultafacil.domain.entity.ProfessionalExperience;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.DegreeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.consultafacil.application.service.professional.profile.ProfessionalProfileMapperTest.buildMinimalProfile;
import static com.consultafacil.application.service.professional.profile.ProfessionalProfileMapperTest.buildUser;
import static org.assertj.core.api.Assertions.assertThat;

class ProfessionalProfileMapperCollectionsTest {

    ProfessionalProfileMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ProfessionalProfileMapper(
                new ProfessionalRatingCalculator(),
                new ProfessionalConsultationCountCalculator());
    }

    @Test
    void toResponseDTO_mapsEducationList() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        ProfessionalEducation edu = ProfessionalEducation.builder()
                .id("edu-1").professionalProfile(profile)
                .degree(DegreeType.GRADUATION).institution("USP")
                .fieldOfStudy("Medicine").graduationYear(2010).build();
        profile.getEducation().add(edu);

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getEducation()).hasSize(1);
        assertThat(dto.getEducation().get(0).id()).isEqualTo("edu-1");
        assertThat(dto.getEducation().get(0).institution()).isEqualTo("USP");
        assertThat(dto.getEducation().get(0).degree()).isEqualTo(DegreeType.GRADUATION);
        assertThat(dto.getEducation().get(0).fieldOfStudy()).isEqualTo("Medicine");
        assertThat(dto.getEducation().get(0).graduationYear()).isEqualTo(2010);
    }

    @Test
    void toResponseDTO_mapsExperienceList() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        ProfessionalExperience exp = ProfessionalExperience.builder()
                .id("exp-1").professionalProfile(profile)
                .position("Cardiologist").institution("Hospital Sao Paulo")
                .startYear(2015).endYear(2020)
                .description("Senior cardiologist role").build();
        profile.getExperience().add(exp);

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getExperience()).hasSize(1);
        assertThat(dto.getExperience().get(0).id()).isEqualTo("exp-1");
        assertThat(dto.getExperience().get(0).position()).isEqualTo("Cardiologist");
        assertThat(dto.getExperience().get(0).institution()).isEqualTo("Hospital Sao Paulo");
        assertThat(dto.getExperience().get(0).startYear()).isEqualTo(2015);
        assertThat(dto.getExperience().get(0).endYear()).isEqualTo(2020);
        assertThat(dto.getExperience().get(0).description()).isEqualTo("Senior cardiologist role");
    }

    @Test
    void toResponseDTO_mapsCertificateList() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        ProfessionalCertificate cert = ProfessionalCertificate.builder()
                .id("cert-1").professionalProfile(profile)
                .title("Advanced Cardiac Life Support")
                .issuingOrganization("AHA").issueYear(2019)
                .certificateUrl("https://cert.example.com/cert-1").build();
        profile.getCertificates().add(cert);

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getCertificates()).hasSize(1);
        assertThat(dto.getCertificates().get(0).id()).isEqualTo("cert-1");
        assertThat(dto.getCertificates().get(0).title()).isEqualTo("Advanced Cardiac Life Support");
        assertThat(dto.getCertificates().get(0).issuingOrganization()).isEqualTo("AHA");
        assertThat(dto.getCertificates().get(0).issueYear()).isEqualTo(2019);
        assertThat(dto.getCertificates().get(0).certificateUrl())
                .isEqualTo("https://cert.example.com/cert-1");
    }

    @Test
    void toResponseDTO_multipleEducationEntries_allMapped() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        profile.getEducation().add(ProfessionalEducation.builder()
                .id("edu-1").professionalProfile(profile)
                .degree(DegreeType.GRADUATION).institution("USP")
                .graduationYear(2010).build());
        profile.getEducation().add(ProfessionalEducation.builder()
                .id("edu-2").professionalProfile(profile)
                .degree(DegreeType.MASTER).institution("UNICAMP")
                .fieldOfStudy("Cardiology").graduationYear(2015).build());

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getEducation()).hasSize(2);
    }
}

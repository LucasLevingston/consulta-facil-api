package com.saudefacil.application.service.professional.profile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Personal contact (e-mail, phone) is for the professional and admins; public mappings must omit it. */
class ProfessionalPublicContactTest {

    private static final String EMAIL = "lia.pessoal@example.com";
    private static final String PHONE = "11988887777";

    private final ProfessionalProfileMapper mapper = new ProfessionalProfileMapper(
            new ProfessionalRatingCalculator(), new ProfessionalConsultationCountCalculator());
    private final ProfessionalPublicResponseMapper publicMapper = new ProfessionalPublicResponseMapper(mapper);
    private final ProfessionalProfileSummaryMapper summaryMapper = new ProfessionalProfileSummaryMapper(
            new ProfessionalRatingCalculator(), new ProfessionalConsultationCountCalculator());
    private final ObjectMapper json = new ObjectMapper();

    private static ProfessionalProfile profile() {
        User user = User.builder().id("u-9").name("Dra. Lia").email(EMAIL).phone(PHONE)
                .password("hashed").role(UserRole.PROFESSIONAL).build();
        return ProfessionalProfile.builder()
                .id("prof-9").user(user)
                .specialty(Specialty.CARDIOLOGIA).licenseNumber("CRM-99999")
                .status(ProfessionalProfileStatus.ACTIVE).build();
    }

    @Test
    void publicDto_omitsEmailAndPhone_keepsProfessionalFields() {
        ProfessionalResponseDTO dto = publicMapper.toPublicResponseDTO(profile());

        assertThat(dto.getEmail()).isNull();
        assertThat(dto.getPhone()).isNull();
        assertThat(dto.getName()).isEqualTo("Dra. Lia");
        assertThat(dto.getLicenseNumber()).isEqualTo("CRM-99999");
    }

    @Test
    void ownerDto_keepsEmailAndPhone() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile());

        assertThat(dto.getEmail()).isEqualTo(EMAIL);
        assertThat(dto.getPhone()).isEqualTo(PHONE);
    }

    @Test
    void publicDto_serializedWithoutContactKeys() throws Exception {
        String body = json.writeValueAsString(publicMapper.toPublicResponseDTO(profile()));

        assertThat(body).contains("\"name\":\"Dra. Lia\"");
        assertThat(body).doesNotContain("\"email\"").doesNotContain("\"phone\"");
        assertThat(body).doesNotContain(EMAIL).doesNotContain(PHONE);
    }

    @Test
    void ownerDto_serializedWithContactValues() throws Exception {
        String body = json.writeValueAsString(mapper.toResponseDTO(profile()));

        assertThat(body).contains("\"email\":\"" + EMAIL + "\"");
        assertThat(body).contains("\"phone\":\"" + PHONE + "\"");
    }

    @Test
    void listSummary_omitsEmailAndPhone() throws Exception {
        ProfessionalResponseDTO dto = summaryMapper.toListSummaryDTO(profile());

        assertThat(dto.getEmail()).isNull();
        assertThat(dto.getPhone()).isNull();
        String body = json.writeValueAsString(dto);
        assertThat(body).doesNotContain(EMAIL).doesNotContain(PHONE);
    }
}

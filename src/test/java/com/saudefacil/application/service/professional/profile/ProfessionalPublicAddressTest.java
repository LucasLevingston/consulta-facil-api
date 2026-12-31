package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.ProfessionalProfileStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** Public listings are open to anyone: street-level address fields must not leave the server. */
class ProfessionalPublicAddressTest {

    private static final String ZIP = "58700000";
    private static final String NUMBER = "123";
    private static final String COMPLEMENT = "Apto 45";
    private static final String STREET = "Rua Exemplo das Flores";
    private static final double EXACT_LAT = -7.01234;
    private static final double EXACT_LNG = -37.27891;

    private final ProfessionalProfileMapper mapper = new ProfessionalProfileMapper(
            new ProfessionalRatingCalculator(), new ProfessionalConsultationCountCalculator());
    private final ProfessionalPublicResponseMapper publicMapper = new ProfessionalPublicResponseMapper(mapper);
    private final ProfessionalProfileSummaryMapper summaryMapper = new ProfessionalProfileSummaryMapper(
            new ProfessionalRatingCalculator(), new ProfessionalConsultationCountCalculator());
    private final ObjectMapper json = new ObjectMapper();

    private static ProfessionalProfile profile() {
        User user = User.builder().id("u-7").name("Dr. Rui").email("rui@example.com")
                .password("hashed").role(UserRole.PROFESSIONAL).build();
        return ProfessionalProfile.builder()
                .id("prof-7").user(user)
                .specialty(Specialty.CARDIOLOGIA).licenseNumber("CRM-77777")
                .status(ProfessionalProfileStatus.ACTIVE)
                .city("Patos").state("PB").neighborhood("Centro")
                .address(STREET).latitude(EXACT_LAT).longitude(EXACT_LNG)
                .zipCode(ZIP).streetNumber(NUMBER).complement(COMPLEMENT)
                .build();
    }

    @Test
    void publicDto_withholdsZipStreetNumberAndComplement_keepsCityAndState() {
        ProfessionalResponseDTO dto = publicMapper.toPublicResponseDTO(profile());

        assertThat(dto.getZipCode()).isNull();
        assertThat(dto.getStreetNumber()).isNull();
        assertThat(dto.getComplement()).isNull();
        assertThat(dto.getCity()).isEqualTo("Patos");
        assertThat(dto.getState()).isEqualTo("PB");
    }

    @Test
    void publicDto_serializedWithoutAddressValues() throws Exception {
        String body = json.writeValueAsString(publicMapper.toPublicResponseDTO(profile()));

        assertThat(body).doesNotContain(ZIP).doesNotContain(COMPLEMENT);
        assertThat(body).doesNotContain("\"" + NUMBER + "\"");
        assertThat(body).contains("\"city\":\"Patos\"");
    }

    @Test
    void listSummary_withholdsZipStreetNumberAndComplement() throws Exception {
        ProfessionalResponseDTO dto = summaryMapper.toListSummaryDTO(profile());

        assertThat(dto.getZipCode()).isNull();
        assertThat(dto.getStreetNumber()).isNull();
        assertThat(dto.getComplement()).isNull();
        assertThat(dto.getCity()).isEqualTo("Patos");
        String body = json.writeValueAsString(dto);
        assertThat(body).doesNotContain(ZIP).doesNotContain(COMPLEMENT);
    }

    @Test
    void publicDto_withholdsStreetAddress_keepsNeighborhoodCityAndState() throws Exception {
        ProfessionalResponseDTO dto = publicMapper.toPublicResponseDTO(profile());

        assertThat(dto.getAddress()).isNull();
        assertThat(dto.getNeighborhood()).isEqualTo("Centro");
        assertThat(dto.getCity()).isEqualTo("Patos");
        assertThat(json.writeValueAsString(dto)).doesNotContain(STREET);
    }

    @Test
    void publicDto_roundsCoordinatesToTwoDecimals() {
        ProfessionalResponseDTO dto = publicMapper.toPublicResponseDTO(profile());

        assertThat(dto.getLatitude()).isEqualTo(-7.01);
        assertThat(dto.getLongitude()).isEqualTo(-37.28);
    }

    @Test
    void listSummary_withholdsStreetAddress_andRoundsCoordinates() throws Exception {
        ProfessionalResponseDTO dto = summaryMapper.toListSummaryDTO(profile());

        assertThat(dto.getAddress()).isNull();
        assertThat(dto.getLatitude()).isEqualTo(-7.01);
        assertThat(dto.getLongitude()).isEqualTo(-37.28);
        assertThat(json.writeValueAsString(dto)).doesNotContain(STREET).doesNotContain(String.valueOf(EXACT_LAT));
    }

    @Test
    void ownerDto_keepsStreetAddressAndExactCoordinates() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile());

        assertThat(dto.getAddress()).isEqualTo(STREET);
        assertThat(dto.getLatitude()).isEqualTo(EXACT_LAT);
        assertThat(dto.getLongitude()).isEqualTo(EXACT_LNG);
    }

    @Test
    void ownerDto_keepsZipStreetNumberAndComplement() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile());

        assertThat(dto.getZipCode()).isEqualTo(ZIP);
        assertThat(dto.getStreetNumber()).isEqualTo(NUMBER);
        assertThat(dto.getComplement()).isEqualTo(COMPLEMENT);
    }
}

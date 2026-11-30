package com.consultafacil.application.service.professional.profile;

import com.consultafacil.api.dto.professional.ProfessionalResponseDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.Clinic;
import com.consultafacil.domain.entity.ClinicMember;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.CouncilType;
import com.consultafacil.domain.enums.PaymentMethod;
import com.consultafacil.domain.enums.PaymentTiming;
import com.consultafacil.domain.enums.ProfessionalProfileStatus;
import com.consultafacil.domain.enums.ProfessionalType;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProfessionalProfileMapperTest {

    ProfessionalProfileMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ProfessionalProfileMapper(
                new ProfessionalRatingCalculator(),
                new ProfessionalConsultationCountCalculator());
    }

    static User buildUser() {
        return User.builder()
                .id("user-1").name("Dr. Silva").email("drsilva@clinic.com")
                .phone("11999990000").role(UserRole.PROFESSIONAL)
                .imageUrl("https://cdn.example.com/pic.jpg").build();
    }

    static ProfessionalProfile buildMinimalProfile(User user) {
        return ProfessionalProfile.builder()
                .id("prof-1").user(user)
                .specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-SP-99999")
                .status(ProfessionalProfileStatus.ACTIVE).build();
    }

    @Test
    void toResponseDTO_mapsScalarFields() {
        User user = buildUser();
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .id("prof-1").user(user)
                .profession(ProfessionalType.MEDICO).specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-SP-12345").status(ProfessionalProfileStatus.ACTIVE)
                .city("São Paulo").state("SP").address("Rua das Flores, 100")
                .latitude(-23.5505).longitude(-46.6333)
                .consultationPrice(new BigDecimal("250.00"))
                .paymentTiming(PaymentTiming.AT_CONSULTATION)
                .instagramUrl("https://instagram.com/drsilva")
                .linkedinUrl("https://linkedin.com/in/drsilva")
                .websiteUrl("https://drsilva.com")
                .facebookUrl("https://facebook.com/drsilva")
                .bio("20 years experience").councilType(CouncilType.CRM)
                .councilState("SP").zipCode("01001-000").neighborhood("Centro")
                .streetNumber("100").complement("Sala 5").build();

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getId()).isEqualTo("prof-1");
        assertThat(dto.getUserId()).isEqualTo("user-1");
        assertThat(dto.getName()).isEqualTo("Dr. Silva");
        assertThat(dto.getEmail()).isEqualTo("drsilva@clinic.com");
        assertThat(dto.getProfession()).isEqualTo("MEDICO");
        assertThat(dto.getSpecialty()).isEqualTo("CARDIOLOGIA");
        assertThat(dto.getLicenseNumber()).isEqualTo("CRM-SP-12345");
        assertThat(dto.getCity()).isEqualTo("São Paulo");
        assertThat(dto.getState()).isEqualTo("SP");
        assertThat(dto.getConsultationPrice()).isEqualByComparingTo("250.00");
        assertThat(dto.getCouncilType()).isEqualTo("CRM");
        assertThat(dto.getZipCode()).isEqualTo("01001-000");
    }

    @Test
    void toResponseDTO_nullProfessionAndCouncil_mapsNullStrings() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(buildMinimalProfile(buildUser()));
        assertThat(dto.getProfession()).isNull();
        assertThat(dto.getCouncilType()).isNull();
    }

    @Test
    void toResponseDTO_noClinicMemberships_clinicFieldsNull() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(buildMinimalProfile(buildUser()));
        assertThat(dto.getClinicId()).isNull();
        assertThat(dto.getClinicName()).isNull();
    }

    @Test
    void toResponseDTO_withClinicMembership_mapsFirstClinic() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        Clinic clinic = new Clinic();
        clinic.setId("clinic-1");
        clinic.setName("Clinica Saude");
        profile.getClinicMemberships().add(
                ClinicMember.builder().clinic(clinic).professionalProfile(profile).build());

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getClinicId()).isEqualTo("clinic-1");
        assertThat(dto.getClinicName()).isEqualTo("Clinica Saude");
    }

    @Test
    void toResponseDTO_noAppointments_ratingNullCountZero() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(buildMinimalProfile(buildUser()));
        assertThat(dto.getRating()).isNull();
        assertThat(dto.getConsultationCount()).isEqualTo(0);
    }

    @Test
    void toResponseDTO_completedAppointmentsWithRatings_computesAverage() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        profile.getAppointments().add(Appointment.builder().id("a1")
                .professional(profile).status(AppointmentStatus.COMPLETED).rating(4).build());
        profile.getAppointments().add(Appointment.builder().id("a2")
                .professional(profile).status(AppointmentStatus.COMPLETED).rating(5).build());

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getRating()).isEqualTo(4.5);
        assertThat(dto.getConsultationCount()).isEqualTo(2);
    }

    @Test
    void toResponseDTO_appointmentsNoRating_ratingIsNull() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        profile.getAppointments().add(Appointment.builder().id("a1")
                .professional(profile).status(AppointmentStatus.COMPLETED).rating(null).build());

        assertThat(mapper.toResponseDTO(profile).getRating()).isNull();
    }

    @Test
    void toResponseDTO_nonCompletedAppointments_consultationCountZero() {
        User user = buildUser();
        ProfessionalProfile profile = buildMinimalProfile(user);
        profile.getAppointments().add(Appointment.builder().id("a1")
                .professional(profile).status(AppointmentStatus.PENDING).rating(null).build());

        assertThat(mapper.toResponseDTO(profile).getConsultationCount()).isEqualTo(0);
    }

    @Test
    void toResponseDTO_emptyCollections_returnsEmptyLists() {
        ProfessionalResponseDTO dto = mapper.toResponseDTO(buildMinimalProfile(buildUser()));
        assertThat(dto.getEducation()).isEmpty();
        assertThat(dto.getExperience()).isEmpty();
        assertThat(dto.getCertificates()).isEmpty();
    }

    @Test
    void toResponseDTO_mapsPaymentMethods() {
        User user = buildUser();
        ProfessionalProfile profile = ProfessionalProfile.builder()
                .id("prof-3").user(user).specialty(Specialty.CARDIOLOGIA)
                .licenseNumber("CRM-SP-77777").status(ProfessionalProfileStatus.ACTIVE)
                .acceptedPaymentMethods(Set.of(PaymentMethod.CREDIT_CARD, PaymentMethod.PIX))
                .build();

        ProfessionalResponseDTO dto = mapper.toResponseDTO(profile);

        assertThat(dto.getAcceptedPaymentMethods())
                .containsExactlyInAnyOrder(PaymentMethod.CREDIT_CARD, PaymentMethod.PIX);
    }
}

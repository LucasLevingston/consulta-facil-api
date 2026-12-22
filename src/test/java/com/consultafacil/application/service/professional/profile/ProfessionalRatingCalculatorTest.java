package com.consultafacil.application.service.professional.profile;

import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProfessionalRatingCalculatorTest {

    ProfessionalRatingCalculator calculator;

    User professional;
    ProfessionalProfile profile;

    @BeforeEach
    void setUp() {
        calculator = new ProfessionalRatingCalculator();

        professional = User.builder()
                .id("prof-1")
                .name("Dr. Silva")
                .email("silva@e.com")
                .role(UserRole.PROFESSIONAL)
                .build();

        profile = ProfessionalProfile.builder()
                .id("profile-1")
                .user(professional)
                .appointments(new ArrayList<>())
                .build();
    }

    @Test
    void computeRating_withMultipleRatings_calculatesAverageRoundedToOneDecimal() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(5)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(4)
                .build();

        Appointment appt3 = Appointment.builder()
                .id("appt-3")
                .professional(profile)
                .rating(3)
                .build();

        profile.setAppointments(List.of(appt1, appt2, appt3));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(4.0);
    }

    @Test
    void computeRating_withPerfectRatings_returnsMaxRating() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(5)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(5)
                .build();

        profile.setAppointments(List.of(appt1, appt2));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(5.0);
    }

    @Test
    void computeRating_noRatings_returnsNull() {
        profile.setAppointments(new ArrayList<>());

        Double result = calculator.computeRating(profile);

        assertThat(result).isNull();
    }

    @Test
    void computeRating_appointmentsWithoutRatings_ignoresNullRatings() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(5)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(null)
                .build();

        Appointment appt3 = Appointment.builder()
                .id("appt-3")
                .professional(profile)
                .rating(3)
                .build();

        profile.setAppointments(List.of(appt1, appt2, appt3));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(4.0);
    }

    @Test
    void computeRating_singleRating_returnsThatRating() {
        Appointment appt = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(4)
                .build();

        profile.setAppointments(List.of(appt));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(4.0);
    }

    @Test
    void computeRating_roundsCorrectly_twoDecimalToOne() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(5)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(4)
                .build();

        Appointment appt3 = Appointment.builder()
                .id("appt-3")
                .professional(profile)
                .rating(4)
                .build();

        profile.setAppointments(List.of(appt1, appt2, appt3));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(4.3);
    }

    @Test
    void computeRating_lowRatings_calculatesCorrectly() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(1)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(2)
                .build();

        Appointment appt3 = Appointment.builder()
                .id("appt-3")
                .professional(profile)
                .rating(1)
                .build();

        profile.setAppointments(List.of(appt1, appt2, appt3));

        Double result = calculator.computeRating(profile);

        assertThat(result).isEqualTo(1.3);
    }

    @Test
    void computeRating_allNullRatings_returnsNull() {
        Appointment appt1 = Appointment.builder()
                .id("appt-1")
                .professional(profile)
                .rating(null)
                .build();

        Appointment appt2 = Appointment.builder()
                .id("appt-2")
                .professional(profile)
                .rating(null)
                .build();

        profile.setAppointments(List.of(appt1, appt2));

        Double result = calculator.computeRating(profile);

        assertThat(result).isNull();
    }
}

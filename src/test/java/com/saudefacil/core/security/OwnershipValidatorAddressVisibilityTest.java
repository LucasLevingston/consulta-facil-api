package com.saudefacil.core.security;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentModality;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OwnershipValidatorAddressVisibilityTest {

    private static final String PATIENT_USER = "u-patient";
    private static final String PROFESSIONAL_USER = "u-professional";
    private static final String OTHER_USER = "u-other";

    private final OwnershipValidator validator = new OwnershipValidator();

    private static Appointment appointment(AppointmentModality modality, AppointmentStatus status) {
        User patientUser = User.builder().id(PATIENT_USER).email("p@example.com").name("Paciente")
                .password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id(PROFESSIONAL_USER).email("d@example.com").name("Dra. Helena")
                .password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);

        Appointment appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setModality(modality);
        appointment.setStatus(status);
        return appointment;
    }

    @Test
    void patient_seesAddress_forInPersonNonCanceledAppointment() {
        Appointment appt = appointment(AppointmentModality.IN_PERSON, AppointmentStatus.CONFIRMED);

        assertThat(validator.canViewProfessionalAddress(appt, PATIENT_USER)).isTrue();
    }

    @Test
    void professional_seesAddress_forInPersonNonCanceledAppointment() {
        Appointment appt = appointment(AppointmentModality.IN_PERSON, AppointmentStatus.PENDING);

        assertThat(validator.canViewProfessionalAddress(appt, PROFESSIONAL_USER)).isTrue();
    }

    @Test
    void unrelatedUser_neverSeesAddress() {
        Appointment appt = appointment(AppointmentModality.IN_PERSON, AppointmentStatus.CONFIRMED);

        assertThat(validator.canViewProfessionalAddress(appt, OTHER_USER)).isFalse();
    }

    @Test
    void canceledAppointment_hidesAddressFromParticipants() {
        Appointment appt = appointment(AppointmentModality.IN_PERSON, AppointmentStatus.CANCELED);

        assertThat(validator.canViewProfessionalAddress(appt, PATIENT_USER)).isFalse();
        assertThat(validator.canViewProfessionalAddress(appt, PROFESSIONAL_USER)).isFalse();
    }

    @Test
    void onlineAppointment_hidesAddressFromParticipants() {
        Appointment appt = appointment(AppointmentModality.ONLINE, AppointmentStatus.CONFIRMED);

        assertThat(validator.canViewProfessionalAddress(appt, PATIENT_USER)).isFalse();
    }
}

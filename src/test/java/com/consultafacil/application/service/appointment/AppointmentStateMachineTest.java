package com.consultafacil.application.service.appointment;

import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.exception.InvalidStateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Appointment State Machine Tests")
class AppointmentStateMachineTest {

    private Appointment appointment;
    private PatientProfile patient;
    private ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        User patientUser = User.builder()
                .id("u-patient-1")
                .email("patient@email.com")
                .name("João da Silva")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder()
                .id("u-prof-1")
                .email("doctor@email.com")
                .name("Dra. Ana")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();
        professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setScheduledAt(LocalDateTime.now().plusDays(5));
    }

    @Nested
    @DisplayName("Confirm transition")
    class ConfirmTransition {

        @Test
        @DisplayName("Should confirm PENDING appointment successfully")
        void confirmPendingAppointmentSucceeds() {
            appointment.setStatus(AppointmentStatus.PENDING);

            appointment.confirm();

            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        }

        @Test
        @DisplayName("Should reject confirm on CONFIRMED appointment")
        void confirmConfirmedAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CONFIRMED);

            assertThatThrownBy(() -> appointment.confirm())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only PENDING appointments can be confirmed")
                    .hasMessageContaining("CONFIRMED");
        }

        @Test
        @DisplayName("Should reject confirm on COMPLETED appointment")
        void confirmCompletedAppointmentFails() {
            appointment.setStatus(AppointmentStatus.COMPLETED);

            assertThatThrownBy(() -> appointment.confirm())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only PENDING appointments can be confirmed")
                    .hasMessageContaining("COMPLETED");
        }

        @Test
        @DisplayName("Should reject confirm on CANCELED appointment")
        void confirmCanceledAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CANCELED);

            assertThatThrownBy(() -> appointment.confirm())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only PENDING appointments can be confirmed")
                    .hasMessageContaining("CANCELED");
        }
    }

    @Nested
    @DisplayName("Cancel transition")
    class CancelTransition {

        @Test
        @DisplayName("Should cancel PENDING appointment successfully")
        void cancelPendingAppointmentSucceeds() {
            appointment.setStatus(AppointmentStatus.PENDING);

            appointment.cancel("Conflict with another appointment");

            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELED);
            assertThat(appointment.getCancellationReason()).isEqualTo("Conflict with another appointment");
        }

        @Test
        @DisplayName("Should reject cancel on already CANCELED appointment")
        void cancelCanceledAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CANCELED);

            assertThatThrownBy(() -> appointment.cancel("reason"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Cannot cancel appointment with status: CANCELED");
        }

        @Test
        @DisplayName("Should reject cancel on COMPLETED appointment")
        void cancelCompletedAppointmentFails() {
            appointment.setStatus(AppointmentStatus.COMPLETED);

            assertThatThrownBy(() -> appointment.cancel("reason"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Cannot cancel appointment with status: COMPLETED");
        }
    }

    @Nested
    @DisplayName("Complete transition")
    class CompleteTransition {

        @Test
        @DisplayName("Should complete CONFIRMED appointment successfully")
        void completeConfirmedAppointmentSucceeds() {
            appointment.setStatus(AppointmentStatus.CONFIRMED);

            appointment.complete();

            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        }

        @Test
        @DisplayName("Should complete IN_PROGRESS appointment successfully")
        void completeInProgressAppointmentSucceeds() {
            appointment.setStatus(AppointmentStatus.IN_PROGRESS);

            appointment.complete();

            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        }

        @Test
        @DisplayName("Should reject complete on PENDING appointment")
        void completePendingAppointmentFails() {
            appointment.setStatus(AppointmentStatus.PENDING);

            assertThatThrownBy(() -> appointment.complete())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only CONFIRMED or IN_PROGRESS appointments can be completed")
                    .hasMessageContaining("PENDING");
        }

        @Test
        @DisplayName("Should reject complete on CANCELED appointment")
        void completeCanceledAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CANCELED);

            assertThatThrownBy(() -> appointment.complete())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only CONFIRMED or IN_PROGRESS appointments can be completed")
                    .hasMessageContaining("CANCELED");
        }
    }

    @Nested
    @DisplayName("Rate transition")
    class RateTransition {

        @Test
        @DisplayName("Should rate COMPLETED appointment successfully")
        void rateCompletedAppointmentSucceeds() {
            appointment.setStatus(AppointmentStatus.COMPLETED);

            appointment.rate(5, "Excellent service!");

            assertThat(appointment.getRating()).isEqualTo(5);
            assertThat(appointment.getRatingComment()).isEqualTo("Excellent service!");
        }

        @Test
        @DisplayName("Should reject rate on PENDING appointment")
        void ratePendingAppointmentFails() {
            appointment.setStatus(AppointmentStatus.PENDING);

            assertThatThrownBy(() -> appointment.rate(4, "comment"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only COMPLETED appointments can be rated");
        }

        @Test
        @DisplayName("Should reject rate on CONFIRMED appointment")
        void rateConfirmedAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CONFIRMED);

            assertThatThrownBy(() -> appointment.rate(3, "comment"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only COMPLETED appointments can be rated");
        }

        @Test
        @DisplayName("Should reject rate on CANCELED appointment")
        void rateCanceledAppointmentFails() {
            appointment.setStatus(AppointmentStatus.CANCELED);

            assertThatThrownBy(() -> appointment.rate(2, "comment"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only COMPLETED appointments can be rated");
        }

        @Test
        @DisplayName("Should reject double-rating COMPLETED appointment")
        void doubleRateCompletedAppointmentFails() {
            appointment.setStatus(AppointmentStatus.COMPLETED);
            appointment.setRating(5);

            assertThatThrownBy(() -> appointment.rate(3, "new comment"))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Appointment has already been rated");
        }
    }

    @Nested
    @DisplayName("Full lifecycle")
    class FullLifecycle {

        @Test
        @DisplayName("Should flow through typical lifecycle: PENDING -> CONFIRMED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED")
        void happyPathFlow() {
            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.PENDING);

            appointment.confirm();
            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);

            appointment.checkIn(LocalDateTime.now());
            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);

            appointment.callNext(LocalDateTime.now());
            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.IN_PROGRESS);

            appointment.complete();
            assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);

            appointment.rate(5, "Great");
            assertThat(appointment.getRating()).isEqualTo(5);
        }

        @Test
        @DisplayName("Should prevent concurrent confirmations (domain guards)")
        void domainGuardsMultipleConfirmAttempts() {
            appointment.setStatus(AppointmentStatus.PENDING);
            appointment.confirm();

            assertThatThrownBy(() -> appointment.confirm())
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessageContaining("Only PENDING appointments can be confirmed");
        }

        @Disabled("TODO: needs two real DB transactions to trigger OptimisticLockException " +
                  "from JPA @Version; use Testcontainers integration test with two parallel threads")
        @Test
        @DisplayName("Should throw OptimisticLockException on concurrent DB updates")
        void concurrentUpdateThrowsOptimisticLockException() {
            // Two concurrent transactions loading the same appointment row
            // and each attempting a status transition would cause the second
            // commit to fail with OptimisticLockException because the version
            // column value would have changed.
            // This requires a real database and two separate JPA EntityManager sessions.
        }
    }
}

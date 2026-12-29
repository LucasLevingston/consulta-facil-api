package com.saudefacil.application.scheduler;

import com.saudefacil.application.port.in.user.AnonymizeUserUseCase;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.user.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.scheduling.annotation.Scheduled;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataRetentionSchedulerTest {

    @Mock UserRepositoryPort userRepository;
    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock AnonymizeUserUseCase anonymizeUser;

    DataRetentionScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new DataRetentionScheduler(userRepository, appointmentRepository, anonymizeUser);
    }

    private User userWithId(String id) {
        return User.builder().id(id).name("User " + id).email(id + "@test.com").build();
    }

    private void candidates(User... users) {
        when(userRepository.findByCreatedAtBeforeAndDeletedAtIsNull(any(LocalDateTime.class)))
                .thenReturn(List.of(users));
    }

    @Test
    void anonymizeInactiveUsers_withoutRecentUse_anonymizes() {
        candidates(userWithId("u-1"));

        scheduler.anonymizeInactiveUsers();

        verify(anonymizeUser).execute("u-1");
    }

    @Test
    void anonymizeInactiveUsers_withOpenOrRecentAppointment_keepsTheAccount() {
        candidates(userWithId("u-2"));
        when(appointmentRepository.existsOpenOrRecentForUser(eq("u-2"), any(LocalDateTime.class), anyList()))
                .thenReturn(true);

        scheduler.anonymizeInactiveUsers();

        verify(anonymizeUser, never()).execute(anyString());
    }

    @Test
    void anonymizeInactiveUsers_recentlyChangedOrAdministrator_keepsTheAccount() {
        User changed = userWithId("u-3");
        changed.setUpdatedAt(LocalDateTime.now().minusDays(1));
        User admin = userWithId("u-4");
        admin.setRole(UserRole.ADMIN);
        candidates(changed, admin);

        scheduler.anonymizeInactiveUsers();

        verify(anonymizeUser, never()).execute(anyString());
    }

    @Test
    void anonymizeInactiveUsers_emptyUserList_anonymizeNeverCalled() {
        candidates();

        scheduler.anonymizeInactiveUsers();

        verify(anonymizeUser, never()).execute(anyString());
    }

    @Test
    void anonymizeInactiveUsers_exceptionDuringOneUser_continuesNext() {
        candidates(userWithId("u-5"), userWithId("u-6"));
        doThrow(new RuntimeException("anonymize failed")).when(anonymizeUser).execute("u-5");

        scheduler.anonymizeInactiveUsers();

        verify(anonymizeUser).execute("u-5");
        verify(anonymizeUser).execute("u-6");
    }

    @Test
    void anonymizeInactiveUsers_runsOnServerZone_notHardcodedBrazilZone() throws NoSuchMethodException {
        Scheduled scheduled = DataRetentionScheduler.class
                .getMethod("anonymizeInactiveUsers")
                .getAnnotation(Scheduled.class);

        assertThat(scheduled.zone()).isEmpty();
    }

    @Test
    void anonymizeInactiveUsers_cutoffIsFiveYearsBeforeServerNow() {
        candidates();
        LocalDateTime before = LocalDateTime.now().minusYears(5).minusMinutes(1);

        scheduler.anonymizeInactiveUsers();

        ArgumentCaptor<LocalDateTime> cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(userRepository).findByCreatedAtBeforeAndDeletedAtIsNull(cutoff.capture());
        LocalDateTime after = LocalDateTime.now().minusYears(5).plusMinutes(1);
        assertThat(cutoff.getValue()).isBetween(before, after);
    }
}

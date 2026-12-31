package com.saudefacil.application.service.patient;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.patient.MedicalRecordRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdatePatientMedicalRecordsInputTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    MedicalRecordRepositoryPort medicalRecordRepository;

    UpdatePatientMedicalRecordsService service;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("user-1").name("Maria").email("maria@email.com").build();
        PatientProfile profile = PatientProfile.builder().id("pat-1").user(user).build();
        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));

        service = new UpdatePatientMedicalRecordsService(
                patientProfileRepository, medicalRecordRepository, new MedicalRecordMapper());
    }

    private void assertRejected(Map<String, Object> updates) {
        assertThatThrownBy(() -> service.execute("user-1", updates))
                .isInstanceOf(BadRequestException.class);
        verify(medicalRecordRepository, never()).save(any());
    }

    @Test
    void execute_unknownBloodType_returns400() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("bloodType", "Z_POSITIVE");

        assertRejected(updates);
    }

    @Test
    void execute_nonNumericHeight_returns400() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("height", "tall");

        assertRejected(updates);
    }

    @Test
    void execute_booleanWeight_returns400() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("weight", Boolean.TRUE);

        assertRejected(updates);
    }

    @Test
    void execute_listHeight_returns400() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("height", java.util.List.of("1.75"));

        assertRejected(updates);
    }

    @Test
    void execute_zeroOrNegativeMeasurement_returns400() {
        Map<String, Object> zero = new HashMap<>();
        zero.put("height", "0");
        assertRejected(zero);

        Map<String, Object> negative = new HashMap<>();
        negative.put("weight", "-70");
        assertRejected(negative);
    }

    @Test
    void execute_invalidValueNeverPartiallySaves() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("allergies", "pollen");
        updates.put("height", "abc");

        assertRejected(updates);
    }
}

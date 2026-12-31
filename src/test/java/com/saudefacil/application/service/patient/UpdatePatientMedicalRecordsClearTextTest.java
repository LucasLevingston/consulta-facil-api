package com.saudefacil.application.service.patient;

import com.saudefacil.domain.entity.MedicalRecord;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdatePatientMedicalRecordsClearTextTest {

    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock MedicalRecordRepositoryPort medicalRecordRepository;

    UpdatePatientMedicalRecordsService service;
    PatientProfile profile;
    MedicalRecord existing;

    @BeforeEach
    void setUp() {
        User user = User.builder().id("user-1").name("Maria").email("maria@email.com").build();
        profile = PatientProfile.builder().id("pat-1").user(user).build();
        existing = MedicalRecord.builder()
                .id("rec-1")
                .patientProfile(profile)
                .allergies("pollen")
                .currentMedication("Metformin 500mg")
                .familyMedicalHistory("diabetes")
                .pastMedicalHistory("appendicitis 2010")
                .build();
        profile.setMedicalRecord(existing);

        service = new UpdatePatientMedicalRecordsService(
                patientProfileRepository, medicalRecordRepository, new MedicalRecordMapper());

        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));
        when(medicalRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_explicitNullTextFields_clearsThem() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("allergies", null);
        updates.put("currentMedication", null);
        updates.put("familyMedicalHistory", null);
        updates.put("pastMedicalHistory", null);

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result.get("allergies")).isNull();
        assertThat(result.get("currentMedication")).isNull();
        assertThat(result.get("familyMedicalHistory")).isNull();
        assertThat(result.get("pastMedicalHistory")).isNull();
        assertThat(existing.getAllergies()).isNull();
        assertThat(existing.getCurrentMedication()).isNull();
    }

    @Test
    void execute_absentTextFields_keepStoredValues() {
        Map<String, Object> result = service.execute("user-1", Map.of("height", "1.70"));

        assertThat(result.get("allergies")).isEqualTo("pollen");
        assertThat(result.get("currentMedication")).isEqualTo("Metformin 500mg");
        assertThat(result.get("familyMedicalHistory")).isEqualTo("diabetes");
        assertThat(result.get("pastMedicalHistory")).isEqualTo("appendicitis 2010");
    }

    @Test
    void execute_blankTextFields_keepStoredValues() {
        Map<String, Object> result = service.execute("user-1", Map.of(
                "allergies", "   ",
                "currentMedication", "",
                "familyMedicalHistory", " ",
                "pastMedicalHistory", ""));

        assertThat(result.get("allergies")).isEqualTo("pollen");
        assertThat(result.get("currentMedication")).isEqualTo("Metformin 500mg");
        assertThat(result.get("familyMedicalHistory")).isEqualTo("diabetes");
        assertThat(result.get("pastMedicalHistory")).isEqualTo("appendicitis 2010");
    }

    @Test
    void execute_nullAllergiesWithOtherText_clearsOnlyThatField() {
        Map<String, Object> updates = new HashMap<>();
        updates.put("allergies", null);
        updates.put("currentMedication", "Losartana 50mg");

        Map<String, Object> result = service.execute("user-1", updates);

        assertThat(result.get("allergies")).isNull();
        assertThat(result.get("currentMedication")).isEqualTo("Losartana 50mg");
        assertThat(result.get("familyMedicalHistory")).isEqualTo("diabetes");
    }
}

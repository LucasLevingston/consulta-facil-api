package com.consultafacil.application.service.patient;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.MedicalRecord;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.enums.BloodType;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPatientMedicalRecordsServiceTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    MedicalRecordMapper mapper;

    GetPatientMedicalRecordsService service;

    @BeforeEach
    void setUp() {
        service = new GetPatientMedicalRecordsService(patientProfileRepository, mapper);
    }

    @Test
    void execute_returnsMedicalRecordsMap_whenPatientAndRecordsExist() {
        LocalDateTime now = LocalDateTime.now();

        MedicalRecord medicalRecord = MedicalRecord.builder()
                .id("mr-1")
                .allergies("Penicillin allergy")
                .currentMedication("Lisinopril")
                .familyMedicalHistory("Hypertension")
                .pastMedicalHistory("Appendectomy")
                .privacyConsent(true)
                .treatmentConsent(true)
                .disclosureConsent(true)
                .bloodType(BloodType.O_POSITIVE)
                .height(new BigDecimal("180.00"))
                .weight(new BigDecimal("75.00"))
                .createdAt(now)
                .updatedAt(now)
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-1")
                .medicalRecord(medicalRecord)
                .build();

        Map<String, Object> expectedMap = Map.of(
                "id", "mr-1",
                "allergies", "Penicillin allergy",
                "currentMedication", "Lisinopril",
                "bloodType", "O_POSITIVE",
                "height", new BigDecimal("180.00"),
                "weight", new BigDecimal("75.00")
        );

        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(patientProfile));
        when(mapper.toResponseMap(medicalRecord)).thenReturn(expectedMap);

        Map<String, Object> result = service.execute("user-1");

        assertThat(result).isNotNull();
        assertThat(result).containsEntry("id", "mr-1");
        assertThat(result).containsEntry("allergies", "Penicillin allergy");

        verify(patientProfileRepository).findByUserId("user-1");
        verify(mapper).toResponseMap(medicalRecord);
    }

    @Test
    void execute_returnsEmptyMap_whenMedicalRecordIsNull() {
        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-1")
                .medicalRecord(null)
                .build();

        when(patientProfileRepository.findByUserId("user-1")).thenReturn(Optional.of(patientProfile));

        Map<String, Object> result = service.execute("user-1");

        assertThat(result).isEmpty();
        verify(patientProfileRepository).findByUserId("user-1");
    }

    @Test
    void execute_throwsResourceNotFoundException_whenPatientProfileNotFound() {
        when(patientProfileRepository.findByUserId("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient profile not found");

        verify(patientProfileRepository).findByUserId("unknown");
    }

    @Test
    void execute_returnsMappedRecord_withAllFields() {
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 15, 10, 30, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2024, 6, 20, 14, 45, 0);

        MedicalRecord medicalRecord = MedicalRecord.builder()
                .id("mr-100")
                .allergies("Sulfonamides, Penicillin")
                .currentMedication("Lisinopril 10mg, Metformin 500mg")
                .familyMedicalHistory("Hypertension (father), Diabetes (mother)")
                .pastMedicalHistory("Appendectomy (2015), Fracture (2018)")
                .privacyConsent(true)
                .treatmentConsent(true)
                .disclosureConsent(false)
                .bloodType(BloodType.A_POSITIVE)
                .height(new BigDecimal("175.00"))
                .weight(new BigDecimal("80.00"))
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();

        PatientProfile patientProfile = PatientProfile.builder()
                .id("pat-100")
                .medicalRecord(medicalRecord)
                .build();

        Map<String, Object> expectedMap = new java.util.HashMap<>();
        expectedMap.put("id", "mr-100");
        expectedMap.put("allergies", "Sulfonamides, Penicillin");
        expectedMap.put("currentMedication", "Lisinopril 10mg, Metformin 500mg");
        expectedMap.put("familyMedicalHistory", "Hypertension (father), Diabetes (mother)");
        expectedMap.put("pastMedicalHistory", "Appendectomy (2015), Fracture (2018)");
        expectedMap.put("privacyConsent", true);
        expectedMap.put("treatmentConsent", true);
        expectedMap.put("disclosureConsent", false);
        expectedMap.put("bloodType", "A_POSITIVE");
        expectedMap.put("height", new BigDecimal("175.00"));
        expectedMap.put("weight", new BigDecimal("80.00"));
        expectedMap.put("createdAt", createdAt);
        expectedMap.put("updatedAt", updatedAt);

        when(patientProfileRepository.findByUserId("user-100")).thenReturn(Optional.of(patientProfile));
        when(mapper.toResponseMap(medicalRecord)).thenReturn(expectedMap);

        Map<String, Object> result = service.execute("user-100");

        assertThat(result).containsAllEntriesOf(expectedMap);
        assertThat(result.get("allergies")).isEqualTo("Sulfonamides, Penicillin");
        assertThat(result.get("bloodType")).isEqualTo("A_POSITIVE");
        assertThat(result.get("disclosureConsent")).isEqualTo(false);

        verify(patientProfileRepository).findByUserId("user-100");
        verify(mapper).toResponseMap(medicalRecord);
    }
}

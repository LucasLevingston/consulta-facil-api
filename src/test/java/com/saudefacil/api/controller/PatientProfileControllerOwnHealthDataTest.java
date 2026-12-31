package com.saudefacil.api.controller;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientProfileControllerOwnHealthDataTest extends PatientProfileControllerTestBase {

    @Autowired private EntityManager entityManager;

    private void saveMedicalRecord(Map<String, Object> updates) throws Exception {
        mockMvc.perform(put("/patients/" + patientUserId + "/medical-records")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk());
        // Each request is its own transaction in production; reload like one.
        entityManager.flush();
        entityManager.clear();
    }

    private static Map<String, Object> healthData() {
        return Map.of("allergies", "Penicilina", "currentMedication", "Ibuprofeno",
                "familyMedicalHistory", "Diabetes", "pastMedicalHistory", "Asma",
                "bloodType", "O_POSITIVE", "height", 1.75, "weight", 70,
                "privacyConsent", true, "treatmentConsent", true);
    }

    @Test
    void ownProfileReturnsTheHealthDataThePatientTyped() throws Exception {
        saveMedicalRecord(healthData());

        mockMvc.perform(get("/patients/me").header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", equalTo(patientUserId)))
                .andExpect(jsonPath("$.allergies", equalTo("Penicilina")))
                .andExpect(jsonPath("$.currentMedication", equalTo("Ibuprofeno")))
                .andExpect(jsonPath("$.familyMedicalHistory", equalTo("Diabetes")))
                .andExpect(jsonPath("$.pastMedicalHistory", equalTo("Asma")))
                .andExpect(jsonPath("$.bloodType", equalTo("O_POSITIVE")))
                .andExpect(jsonPath("$.height").value(1.75))
                .andExpect(jsonPath("$.privacyConsent", equalTo(true)))
                .andExpect(jsonPath("$.disclosureConsent", equalTo(false)));
    }

    @Test
    void savingBlankTextNeverErasesStoredData() throws Exception {
        saveMedicalRecord(healthData());
        Map<String, Object> blank = new HashMap<>();
        blank.put("allergies", "");
        blank.put("currentMedication", "   ");

        saveMedicalRecord(blank);

        // familyMedicalHistory and pastMedicalHistory are absent from the body: they keep their data.
        mockMvc.perform(get("/patients/me").header("Authorization", "Bearer " + patientToken))
                .andExpect(jsonPath("$.allergies", equalTo("Penicilina")))
                .andExpect(jsonPath("$.currentMedication", equalTo("Ibuprofeno")))
                .andExpect(jsonPath("$.familyMedicalHistory", equalTo("Diabetes")))
                .andExpect(jsonPath("$.pastMedicalHistory", equalTo("Asma")))
                .andExpect(jsonPath("$.bloodType", equalTo("O_POSITIVE")))
                .andExpect(jsonPath("$.height").value(1.75));
    }

    @Test
    void explicitNullBloodTypeAndHeightClearThem() throws Exception {
        saveMedicalRecord(healthData());
        Map<String, Object> clear = new HashMap<>();
        clear.put("bloodType", null);
        clear.put("height", null);

        saveMedicalRecord(clear);

        mockMvc.perform(get("/patients/me").header("Authorization", "Bearer " + patientToken))
                .andExpect(jsonPath("$.bloodType").value(nullValue()))
                .andExpect(jsonPath("$.height").value(nullValue()))
                .andExpect(jsonPath("$.allergies", equalTo("Penicilina")));
    }

    @Test
    void profileByIdDoesNotExposeHealthData() throws Exception {
        saveMedicalRecord(healthData());

        mockMvc.perform(get("/patients/" + patientUserId)
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allergies").doesNotExist())
                .andExpect(jsonPath("$.bloodType").doesNotExist());
    }

    @Test
    void patientStillCannotReadTheMedicalRecordRoute() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId + "/medical-records")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }
}

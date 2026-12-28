package com.consultafacil.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientProfileControllerMyProfileTest extends PatientProfileControllerTestBase {

    @Test
    void testGetMyProfile() throws Exception {
        mockMvc.perform(get("/patients/me")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", notNullValue()))
                .andExpect(jsonPath("$.name", equalTo("Patient User")))
                .andExpect(jsonPath("$.email", equalTo("patient@example.com")));
    }

    @Test
    void testGetPatientProfileById() throws Exception {
        mockMvc.perform(get("/patients/" + patientUserId)
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId", equalTo(patientUserId)));
    }

    @Test
    void testUpdateMyProfile() throws Exception {
        Map<String, Object> updates = new HashMap<>();
        updates.put("occupation", "Software Engineer");

        mockMvc.perform(put("/patients/me")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupation", equalTo("Software Engineer")));
    }

    @Test
    void testUpdateMyProfilePersistsEveryFieldOfTheForm() throws Exception {
        Map<String, Object> updates = new HashMap<>();
        updates.put("phone", "85977776666");
        updates.put("birthDate", "1990-05-15");
        updates.put("gender", "FEMALE");
        updates.put("address", "Avenida Central, 500");
        updates.put("emergencyContactName", "Maria");
        updates.put("emergencyContactNumber", "85966665555");
        updates.put("allergies", "Penicilina");
        updates.put("privacyConsent", true);

        mockMvc.perform(put("/patients/me")
                .header("Authorization", "Bearer " + patientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updates)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/patients/me")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone", equalTo("85977776666")))
                .andExpect(jsonPath("$.birthDate", equalTo("1990-05-15")))
                .andExpect(jsonPath("$.gender", equalTo("FEMALE")))
                .andExpect(jsonPath("$.address", equalTo("Avenida Central, 500")))
                .andExpect(jsonPath("$.emergencyContactName", equalTo("Maria")))
                .andExpect(jsonPath("$.allergies", equalTo("Penicilina")))
                .andExpect(jsonPath("$.privacyConsent", equalTo(true)));
    }
}
